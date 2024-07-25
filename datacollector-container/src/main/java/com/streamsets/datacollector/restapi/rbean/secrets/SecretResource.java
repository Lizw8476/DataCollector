package com.streamsets.datacollector.restapi.rbean.secrets;

import com.google.common.base.Preconditions;
import com.google.common.base.Strings;
import com.streamsets.datacollector.credential.CredentialStoresTask;
import com.streamsets.datacollector.restapi.RequiresCredentialsDeployed;
import com.streamsets.datacollector.restapi.rbean.lang.RDatetime;
import com.streamsets.datacollector.restapi.rbean.lang.RString;
import com.streamsets.datacollector.restapi.rbean.rest.OkPaginationRestResponse;
import com.streamsets.datacollector.restapi.rbean.rest.OkRestResponse;
import com.streamsets.datacollector.restapi.rbean.rest.PaginationInfo;
import com.streamsets.datacollector.restapi.rbean.rest.RestRequest;
import com.streamsets.datacollector.restapi.rbean.rest.RestResource;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.api.credential.ManagedCredentialStore;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.io.LimitedInputStream;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.Authorization;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.stream.Collectors;
import javax.annotation.security.RolesAllowed;
import javax.inject.Inject;
import javax.ws.rs.Consumes;
import javax.ws.rs.DELETE;
import javax.ws.rs.GET;
import javax.ws.rs.POST;
import javax.ws.rs.Path;
import javax.ws.rs.PathParam;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.Status;
import org.apache.commons.io.IOUtils;
import org.glassfish.jersey.media.multipart.FormDataParam;

@Path("/v1/secrets")
@Produces({"application/json"})
@RequiresCredentialsDeployed
@Api("secrets")
public class SecretResource extends RestResource {
   public static final String SSH_PUBLIC_KEY_SECRET = "sdc/defaultPublicKey";
   public static final String MAX_FILE_SIZE_KB_LIMIT = "auto.managed.default.credentialStoreFileSizeLimitKB";
   public static final long MAX_FILE_SIZE_KB_LIMIT_DEFAULT = 16L;
   public static final String FILE_SIZE_LIMIT_EXCEEDED_ERROR_TEMPLATE = "File Size limit exceeded the allowed limit of {} bytes";
   private final ManagedCredentialStore managedCredentialStore;
   private final String managedCredentialStoreName;
   private final long maxFileSizeLimitBytes;

   @Inject
   public SecretResource(CredentialStoresTask task, Configuration configuration) {
      this.managedCredentialStore = task.getDefaultManagedCredentialStore();
      this.managedCredentialStoreName = configuration.get("auto.managed.default.credentialStores", "");
      this.maxFileSizeLimitBytes = configuration.get("auto.managed.default.credentialStoreFileSizeLimitKB", 16L) * 1024L;
   }

   private void checkCredentialStoreSupported() {
      Preconditions.checkNotNull(this.managedCredentialStore, "Managed Credential store not configured");
   }

   private void setVaultAndSecretNameFromCredentialName(String credentialName, RSecret rSecret) {
      String[] splitByVaultAndSecretName = credentialName.split("/");
      if (splitByVaultAndSecretName.length == 2) {
         String vaultName = splitByVaultAndSecretName[0];
         String secretName = splitByVaultAndSecretName[1];
         rSecret.setVault((RString)(new RString()).setValue(vaultName));
         rSecret.setName((RString)(new RString()).setValue(secretName));
      } else {
         rSecret.setName((RString)(new RString()).setValue(credentialName));
      }

   }

   private void handleFileUpload(String secretName, InputStream upload) throws IOException {
      String secret = IOUtils.toString(new LimitedInputStream(upload, this.maxFileSizeLimitBytes) {
         protected void handleReadOnLimitExceeded() throws IOException {
            throw new IllegalArgumentException(Utils.format("File Size limit exceeded the allowed limit of {} bytes", new Object[]{SecretResource.this.maxFileSizeLimitBytes}));
         }
      });
      this.managedCredentialStore.store(CredentialStoresTask.DEFAULT_SDC_GROUP_AS_LIST, secretName, secret);
   }

   @RolesAllowed({"creator", "admin"})
   @Path("/text/ctx=SecretManage")
   @POST
   @Consumes({"application/json"})
   @ApiOperation(
      value = "Creates Text Secret",
      authorizations = {@Authorization("basic")}
   )
   public OkRestResponse createSecret(RestRequest request) {
      RSecret rSecret = (RSecret)request.getData();
      this.checkCredentialStoreSupported();
      Preconditions.checkArgument(rSecret.getType().getValue() == SecretType.TEXT, "Cannot create a secret of type: {} through this API", rSecret.getType().getValue());
      this.managedCredentialStore.store(CredentialStoresTask.DEFAULT_SDC_GROUP_AS_LIST, (String)rSecret.getVault().getValue() + "/" + (String)rSecret.getName().getValue(), (String)rSecret.getValue().getValue());
      rSecret.getValue().setScrubbed(true);
      rSecret.setCreatedOn(new RDatetime(System.currentTimeMillis()));
      rSecret.setLastModifiedOn(new RDatetime(System.currentTimeMillis()));
      return (OkRestResponse)((OkRestResponse)(new OkRestResponse()).setHttpStatusCode(201)).setData(rSecret);
   }

   @RolesAllowed({"creator", "admin"})
   @Path("/file/ctx=SecretManage")
   @POST
   @Consumes({"multipart/form-data"})
   @Produces({"application/json"})
   @ApiOperation(
      value = "Creates File Secret",
      authorizations = {@Authorization("basic")}
   )
   public OkRestResponse createFileSecret(@FormDataParam("vault") String vault, @FormDataParam("name") String name, @FormDataParam("uploadedFile") InputStream upload) throws IOException {
      this.checkCredentialStoreSupported();
      Preconditions.checkNotNull(vault, "Vault cannot be null");
      Preconditions.checkNotNull(name, "Secret Name cannot be null");
      String secretName = vault + "/" + name;
      this.handleFileUpload(secretName, upload);
      RSecret rSecret = new RSecret();
      rSecret.setCreatedOn(new RDatetime(System.currentTimeMillis()));
      rSecret.setLastModifiedOn(new RDatetime(System.currentTimeMillis()));
      this.setVaultAndSecretNameFromCredentialName(secretName, rSecret);
      return (OkRestResponse)((OkRestResponse)(new OkRestResponse()).setHttpStatusCode(201)).setData(rSecret);
   }

   @RolesAllowed({"creator", "admin"})
   @Path("{secretId}/text/ctx=SecretManage")
   @POST
   @Consumes({"application/json"})
   @ApiOperation(
      value = "Updates Text Secret",
      authorizations = {@Authorization("basic")}
   )
   public OkRestResponse updateSecret(@PathParam("secretId") String id, RestRequest request) {
      RSecret rSecret = (RSecret)request.getData();
      this.checkCredentialStoreSupported();
      Preconditions.checkArgument(rSecret.getType().getValue() == SecretType.TEXT, "Cannot create a secret of type: {} through this API", rSecret.getType().getValue());
      this.managedCredentialStore.store(CredentialStoresTask.DEFAULT_SDC_GROUP_AS_LIST, (String)rSecret.getVault().getValue() + "/" + (String)rSecret.getName().getValue(), (String)rSecret.getValue().getValue());
      rSecret.setLastModifiedOn(new RDatetime(System.currentTimeMillis()));
      rSecret.getValue().setScrubbed(true);
      return (OkRestResponse)((OkRestResponse)(new OkRestResponse()).setHttpStatusCode(201)).setData(rSecret);
   }

   @RolesAllowed({"creator", "admin"})
   @Path("{secretId}/file/ctx=SecretManage")
   @POST
   @Consumes({"multipart/form-data"})
   @Produces({"application/json"})
   @ApiOperation(
      value = "Updates File Secret",
      authorizations = {@Authorization("basic")}
   )
   public OkRestResponse updateFileSecret(@FormDataParam("vault") String vault, @FormDataParam("name") String name, @FormDataParam("uploadedFile") InputStream upload) throws IOException {
      this.checkCredentialStoreSupported();
      Preconditions.checkNotNull(vault, "Vault cannot be null");
      Preconditions.checkNotNull(name, "Secret Name cannot be null");
      String secretName = vault + "/" + name;
      this.handleFileUpload(secretName, upload);
      RSecret rSecret = new RSecret();
      this.setVaultAndSecretNameFromCredentialName(secretName, rSecret);
      rSecret.setLastModifiedOn(new RDatetime(System.currentTimeMillis()));
      return (OkRestResponse)(new OkRestResponse()).setData(rSecret);
   }

   @RolesAllowed({"creator", "admin"})
   @Path("/{secretId}/ctx=SecretManage")
   @DELETE
   @Consumes({"application/json"})
   @ApiOperation(
      value = "Deletes Secret",
      authorizations = {@Authorization("basic")}
   )
   public OkRestResponse deleteSecret(@PathParam("secretId") String id) {
      this.checkCredentialStoreSupported();
      this.managedCredentialStore.delete(id);
      RSecret rSecret = new RSecret();
      this.setVaultAndSecretNameFromCredentialName(id, rSecret);
      return (OkRestResponse)(new OkRestResponse()).setData(rSecret);
   }

   @RolesAllowed({"creator", "admin"})
   @Path("/ctx=SecretList")
   @GET
   @ApiOperation(
      value = "Lists Secret",
      authorizations = {@Authorization("basic")}
   )
   public OkPaginationRestResponse listSecrets(@Context PaginationInfo paginationInfo) {
      this.checkCredentialStoreSupported();
      List secrets = (List)this.managedCredentialStore.getNames().stream().map((s) -> {
         RSecret rSecret = new RSecret();
         this.setVaultAndSecretNameFromCredentialName(s, rSecret);
         rSecret.getValue().setScrubbed(true);
         return rSecret;
      }).collect(Collectors.toList());
      return (OkPaginationRestResponse)(new OkPaginationRestResponse(paginationInfo)).setData(secrets);
   }

   @RolesAllowed({"creator", "admin"})
   @Path("/sshTunnelPublicKey")
   @GET
   @Produces({"application/json"})
   @ApiOperation(
      value = "Get Default SSH Tunnel Public Key",
      response = String.class,
      authorizations = {@Authorization("basic")}
   )
   public Response getSshTunnelPublicKey() {
      this.checkCredentialStoreSupported();
      CredentialValue publicKeyVal = this.managedCredentialStore.get("all", "sdc/defaultPublicKey", null);
      if (publicKeyVal != null) {
         String publicKey = publicKeyVal.get();
         return !Strings.isNullOrEmpty(publicKey) ? Response.ok(publicKey).build() : Response.status(Status.INTERNAL_SERVER_ERROR).entity("Data Collector's public key is empty").build();
      } else {
         return Response.status(Status.INTERNAL_SERVER_ERROR).entity(Utils.format("Data Collector's managed credential store {} is not seeded with public key, please check the configuration", new Object[0])).build();
      }
   }

   @RolesAllowed({"creator", "admin"})
   @Path("/get")
   @GET
   @Produces({"text/plain"})
   @ApiOperation(
      value = "Checks whether managed secret store is ready",
      response = String.class,
      authorizations = {@Authorization("basic")}
   )
   public Response getSecretValueReady() {
      return this.managedCredentialStore == null ? Response.status(Status.NOT_IMPLEMENTED).entity("Error: Not implemented").build() : Response.ok().entity(this.managedCredentialStoreName).build();
   }
}
