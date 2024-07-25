package com.streamsets.pipeline.stage.config.elasticsearch;

import com.google.common.base.Throwables;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionVerifier;
import com.streamsets.pipeline.api.ConnectionVerifierDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.stage.connection.elasticsearch.ElasticsearchConnection;
import com.streamsets.pipeline.stage.connection.elasticsearch.ElasticsearchConnectionGroups;
import com.streamsets.pipeline.stage.lib.aws.AWSUtil;
import com.streamsets.pipeline.stage.lib.aws.AwsRegion;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.KeyManagementException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.cert.CertificateException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import javax.net.ssl.SSLContext;
import org.apache.commons.codec.binary.Base64;
import org.apache.http.Header;
import org.apache.http.HttpHost;
import org.apache.http.HttpRequestInterceptor;
import org.apache.http.message.BasicHeader;
import org.apache.http.ssl.SSLContexts;
import org.apache.http.ssl.TrustStrategy;
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestClientBuilder;

@StageDef(
   version = 1,
   label = "Elasticsearch Connection Verifier",
   description = "Verifies a connection to an Elasticsearch server",
   upgraderDef = "upgrader/ElaticsearchConnectionVerifier.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(ElasticsearchConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_ELASTICSEARCH",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class ElasticsearchConnectionVerifier extends ConnectionVerifier {
   private static final String ES_SERVICE_NAME = "es";
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_ELASTICSEARCH",
      defaultValue = "MANUAL",
      label = "Connection"
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public ElasticsearchConnection connection;
   private RestClient restClient;

   protected List initConnection() {
      List issues = new ArrayList();
      List httpURIs = this.connection.getServerURL();
      int numHosts = httpURIs.size();
      HttpHost[] hosts = new HttpHost[numHosts];

      for(int i = 0; i < numHosts; ++i) {
         hosts[i] = HttpHost.create((String)httpURIs.get(i));
      }

      RestClientBuilder restClientBuilder = RestClient.builder(hosts);

      try {
         List headers = new ArrayList();
         if (this.connection.useSecurity) {
            this.restClient = this.createSecureRESTClient(restClientBuilder, headers, issues);
         } else {
            this.restClient = restClientBuilder.build();
         }

         if (issues.isEmpty()) {
            this.restClient.performRequest("GET", "/", (Header[])headers.toArray(new Header[0]));
         }
      } catch (Exception var7) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(ElasticsearchConnectionGroups.ELASTIC_SEARCH.name(), "connection.serverUrl", Errors.ELASTICSEARCH_43, new Object[]{httpURIs.stream().map(HttpHost::create).map(HttpHost::toHostString).collect(Collectors.joining(",")), var7.getMessage(), var7}));
      }

      return issues;
   }

   private RestClient createSecureRESTClient(RestClientBuilder restClientBuilder, List headers, List issues) {
      RestClient result = null;

      try {
         SSLContext sslContext = this.createSSLContext();
         switch (this.connection.securityConfig.securityMode) {
            case BASIC:
               headers.add(this.createAuthHeader());
               result = restClientBuilder.setHttpClientConfigCallback((hacb) -> {
                  return hacb.setSSLContext(sslContext);
               }).build();
               break;
            case AWSSIGV4:
               HttpRequestInterceptor interceptor = this.createAWSInterceptor();
               result = restClientBuilder.setHttpClientConfigCallback((hacb) -> {
                  return hacb.setSSLContext(sslContext).addInterceptorLast(interceptor);
               }).build();
         }
      } catch (KeyStoreException | NoSuchAlgorithmException | KeyManagementException | CertificateException | IOException var7) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(ElasticsearchConnectionGroups.SECURITY.name(), "connection.securityConfig.sslTrustStorePath", Errors.ELASTICSEARCH_12, new Object[]{Optional.ofNullable(var7.getMessage()).orElse("no details provided"), var7}));
      }

      return result;
   }

   private HttpRequestInterceptor createAWSInterceptor() {
      AwsRegion awsRegion = this.connection.securityConfig.awsRegion;
      return AWSUtil.getAwsSigV4Interceptor("es", awsRegion, this.connection.securityConfig.endpoint, this.connection.securityConfig.awsAccessKeyId, this.connection.securityConfig.awsSecretAccessKey);
   }

   private SSLContext createSSLContext() throws NoSuchAlgorithmException, KeyStoreException, IOException, CertificateException, KeyManagementException {
      SSLContext sslContext = null;
      if (this.connection.securityConfig.enableSSL) {
         Path path = Paths.get(this.connection.securityConfig.sslTrustStorePath);
         String trustStorePass = this.connection.securityConfig.sslTrustStorePassword.get();
         KeyStore keyStore = KeyStore.getInstance("jks");
         InputStream is = Files.newInputStream(path);

         try {
            keyStore.load(is, trustStorePass.toCharArray());
         } catch (Throwable var9) {
            if (is != null) {
               try {
                  is.close();
               } catch (Throwable var8) {
                  var9.addSuppressed(var8);
               }
            }

            throw var9;
         }

         if (is != null) {
            is.close();
         }

         sslContext = SSLContexts.custom().loadTrustMaterial(keyStore, null).build();
      } else {
         sslContext = SSLContext.getDefault();
      }

      return sslContext;
   }

   private BasicHeader createAuthHeader() {
      String securityUser = this.connection.securityConfig.securityUser.get();
      String securityPassword = this.connection.securityConfig.securityPassword.get();
      String securityData = securityUser.contains(":") ? securityUser : securityUser.concat(":").concat(securityPassword);
      return new BasicHeader("Authorization", "Basic " + Base64.encodeBase64String(securityData.getBytes()));
   }

   protected void destroyConnection() {
      if (this.restClient != null) {
         try {
            this.restClient.close();
         } catch (IOException var2) {
            Throwables.propagate(var2);
         }
      }

   }
}
