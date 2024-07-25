package com.streamsets.datacollector.publicrestapi;

import com.google.common.base.Preconditions;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.restapi.WebServerAgentCondition;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.lib.security.http.CredentialDeploymentResponseJson;
import com.streamsets.lib.security.http.CredentialDeploymentStatus;
import com.streamsets.lib.security.http.CredentialsBeanJson;
import com.streamsets.lib.security.http.RemoteSSOService;
import io.swagger.annotations.Api;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.OpenOption;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.security.InvalidKeyException;
import java.security.KeyFactory;
import java.security.NoSuchAlgorithmException;
import java.security.PublicKey;
import java.security.Signature;
import java.security.SignatureException;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicInteger;
import javax.annotation.security.PermitAll;
import javax.inject.Inject;
import javax.ws.rs.Consumes;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.Status;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.io.Charsets;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Path("/v1/deployment")
@Api("deployment")
@PermitAll
public class CredentialsDeploymentResource {
   private static final Logger LOG = LoggerFactory.getLogger(CredentialsDeploymentResource.class);
   private static final String APPLICATION_TOKEN_TXT = "application-token.txt";
   private static final int MAX_FAILURES_ALLOWED = 100;
   static final String DPM_AGENT_PUBLIC_KEY = "streamsets.cluster.manager.public.key";
   private final RuntimeInfo runtimeInfo;
   private final AtomicInteger failedCount = new AtomicInteger(0);

   @Inject
   public CredentialsDeploymentResource(RuntimeInfo runtimeInfo) {
      this.runtimeInfo = runtimeInfo;
   }

   @POST
   @Consumes({"application/json"})
   @Produces({"application/json"})
   @Path("/deployCredentials")
   public Response deployCredentials(CredentialsBeanJson credentialsBeanJson) throws Exception {
      LOG.info("Credentials have been received. Validating..");
      boolean isValid = this.validateSignature(credentialsBeanJson);
      if (isValid) {
         CredentialDeploymentStatus credentialDeploymentStatus;
         if (!WebServerAgentCondition.getReceivedCredentials()) {
            this.deployDPMToken(credentialsBeanJson);
            this.handleKerberos(credentialsBeanJson);
            WebServerAgentCondition.setCredentialsReceived();
            credentialDeploymentStatus = CredentialDeploymentStatus.CREDENTIAL_USED_AND_DEPLOYED;
         } else {
            LOG.info("Credentials already received, so not using the token");
            credentialDeploymentStatus = CredentialDeploymentStatus.CREDENTIAL_NOT_USED_ALREADY_DEPLOYED;
         }

         return Response.ok(new CredentialDeploymentResponseJson(this.runtimeInfo.getId(), credentialDeploymentStatus)).build();
      } else {
         LOG.warn("Received credentials were invalid, {} of maximum {} attempts", this.failedCount.incrementAndGet(), 100);
         if (this.failedCount.get() > 100) {
            LOG.error("Failed to validate Cluster Manager credentials 100 times, likely due to agent failure or a denial of service attack");
            System.exit(-1);
         }

         return Response.status(Status.BAD_REQUEST).entity("Cannot validate the received credentials").build();
      }
   }

   private boolean validateSignature(CredentialsBeanJson credentialsBeanJson) throws NoSuchAlgorithmException, InvalidKeySpecException, InvalidKeyException, SignatureException {
      String publicKey = (String)Preconditions.checkNotNull(System.getProperty("streamsets.cluster.manager.public.key"));
      X509EncodedKeySpec kspec = new X509EncodedKeySpec(Base64.getDecoder().decode(publicKey));
      KeyFactory kf = KeyFactory.getInstance("RSA");
      PublicKey key = kf.generatePublic(kspec);
      Signature sig = Signature.getInstance("SHA256withRSA");
      sig.initVerify(key);
      sig.update(credentialsBeanJson.getToken().getBytes(Charsets.UTF_8));
      LOG.info("Token : {}, Signature {}", credentialsBeanJson.getToken(), credentialsBeanJson.getTokenSignature());
      return sig.verify(Base64.getDecoder().decode(credentialsBeanJson.getTokenSignature()));
   }

   private void handleKerberos(CredentialsBeanJson credentialsBeanJson) throws IOException {
      if (!StringUtils.isEmpty(credentialsBeanJson.getPrincipal())) {
         LOG.info("Kerberos credentials found, deploying..");
         byte[] decodedKeytab = Base64.getDecoder().decode(credentialsBeanJson.getKeytab());
         java.nio.file.Path keytab = Paths.get(this.runtimeInfo.getConfigDir(), "sdc.keytab");
         Files.write(keytab, decodedKeytab, new OpenOption[]{StandardOpenOption.CREATE, StandardOpenOption.WRITE});
         File sdcProperties = new File(this.runtimeInfo.getConfigDir(), "sdc.properties");
         Configuration conf = new Configuration();
         FileReader reader = new FileReader(sdcProperties);

         try {
            conf.load(reader);
         } catch (Throwable var12) {
            try {
               reader.close();
            } catch (Throwable var9) {
               var12.addSuppressed(var9);
            }

            throw var12;
         }

         reader.close();
         conf.set("kerberos.client.principal", credentialsBeanJson.getPrincipal());
         conf.set("kerberos.client.enabled", true);
         conf.set("kerberos.client.keytab", "sdc.keytab");
         FileWriter writer = new FileWriter(sdcProperties);

         try {
            conf.save(writer);
         } catch (Throwable var11) {
            try {
               writer.close();
            } catch (Throwable var10) {
               var11.addSuppressed(var10);
            }

            throw var11;
         }

         writer.close();
         LOG.info("Kerberos credentials deployed.");
      }

   }

   private void deployDPMToken(CredentialsBeanJson credentialsBeanJson) throws IOException {
      LOG.info("Deploying DPM token");
      File dpmProperties = new File(this.runtimeInfo.getConfigDir(), "dpm.properties");
      Configuration conf = new Configuration();
      Files.write(Paths.get(this.runtimeInfo.getConfigDir(), "application-token.txt"), credentialsBeanJson.getToken().getBytes(Charsets.UTF_8), new OpenOption[]{StandardOpenOption.CREATE, StandardOpenOption.WRITE});
      FileReader reader = new FileReader(dpmProperties);

      try {
         conf.load(reader);
      } catch (Throwable var10) {
         try {
            reader.close();
         } catch (Throwable var7) {
            var10.addSuppressed(var7);
         }

         throw var10;
      }

      reader.close();
      conf.set("dpm.enabled", true);
      conf.set("dpm.appAuthToken", "${file(application-token.txt)}");
      conf.set("dpm.remote.deployment.id", credentialsBeanJson.getDeploymentId());
      this.runtimeInfo.setDeploymentId(credentialsBeanJson.getDeploymentId());
      if (!CollectionUtils.isEmpty(credentialsBeanJson.getLabels())) {
         String labelsString = StringUtils.join(credentialsBeanJson.getLabels().toArray(), ",");
         LOG.info("SDC will have the following Labels: {}", labelsString);
         conf.set("dpm.remote.control.job.labels", labelsString);
      }

      FileWriter writer = new FileWriter(dpmProperties);

      try {
         conf.save(writer);
      } catch (Throwable var9) {
         try {
            writer.close();
         } catch (Throwable var8) {
            var9.addSuppressed(var8);
         }

         throw var9;
      }

      writer.close();
      RemoteSSOService.persistNewDpmBaseUrl(conf.getFilRefsBaseDir(), credentialsBeanJson.getDpmUrl());
      this.runtimeInfo.setDPMEnabled(true);
      LOG.info("DPM token deployed");
   }
}
