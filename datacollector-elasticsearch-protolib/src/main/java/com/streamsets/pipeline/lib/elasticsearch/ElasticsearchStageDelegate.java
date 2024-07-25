package com.streamsets.pipeline.lib.elasticsearch;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSyntaxException;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.config.elasticsearch.ElasticsearchConfig;
import com.streamsets.pipeline.stage.config.elasticsearch.Errors;
import com.streamsets.pipeline.stage.connection.elasticsearch.ElasticsearchConnectionGroups;
import com.streamsets.pipeline.stage.connection.elasticsearch.SecurityMode;
import com.streamsets.pipeline.stage.lib.aws.AWSUtil;
import com.streamsets.pipeline.stage.lib.aws.AwsRegion;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.KeyManagementException;
import java.security.KeyStore;
import java.security.KeyStoreException;
import java.security.NoSuchAlgorithmException;
import java.security.cert.CertificateException;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.net.ssl.SSLContext;
import org.apache.commons.codec.binary.Base64;
import org.apache.commons.lang.StringUtils;
import org.apache.http.Header;
import org.apache.http.HttpEntity;
import org.apache.http.HttpHost;
import org.apache.http.HttpRequestInterceptor;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.StringEntity;
import org.apache.http.message.BasicHeader;
import org.apache.http.ssl.SSLContexts;
import org.apache.http.ssl.TrustStrategy;
import org.elasticsearch.client.Response;
import org.elasticsearch.client.ResponseException;
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestClientBuilder;
import org.elasticsearch.client.sniff.ElasticsearchHostsSniffer;
import org.elasticsearch.client.sniff.HostsSniffer;
import org.elasticsearch.client.sniff.Sniffer;
import org.elasticsearch.client.sniff.ElasticsearchHostsSniffer.Scheme;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ElasticsearchStageDelegate {
   private static final Logger LOG = LoggerFactory.getLogger(ElasticsearchStageDelegate.class);
   private static final Pattern URI_PATTERN = Pattern.compile("(https?://)?[^\\r\\n\\v\\f\\t :]+(:(\\d+))?");
   private static final String AWS_SERVICE_NAME = "es";
   private static final JsonParser JSON_PARSER = new JsonParser();
   private static final Gson GSON;
   private static final String VALID_PROPERTY_NAME = "valid";
   private static final String QUERY_PROPERTY_NAME = "query";
   private static final String VALIDATE_QUERY_PATH = "/_validate/query";
   private final Stage.Context context;
   private final ElasticsearchConfig conf;
   private RestClient restClient;
   private Sniffer sniffer;
   private String version = "not-known";
   private int majorVersion = -1;
   private int responseTimeoutMillis = 30000;

   public ElasticsearchStageDelegate(Stage.Context context, ElasticsearchConfig conf) {
      this.context = context;
      this.conf = conf;
   }

   public List init(String prefix, List issues) {
      if (!this.conf.connection.port.trim().isEmpty()) {
         try {
            Integer.parseInt(this.conf.connection.port);
         } catch (NumberFormatException var15) {
            issues.add(this.getContext().createConfigIssue(ElasticsearchConnectionGroups.ELASTIC_SEARCH.name(), prefix + "." + "connection.port", Errors.ELASTICSEARCH_53, new Object[]{this.conf.connection.port}));
         }
      }

      List serverURL = this.conf.connection.getServerURL();
      String securityPassword;
      if (this.conf.connection.serverUrl.isEmpty()) {
         issues.add(this.context.createConfigIssue(ElasticsearchConnectionGroups.ELASTIC_SEARCH.name(), prefix + "." + "connection.serverUrl", Errors.ELASTICSEARCH_06, new Object[0]));
      } else {
         Iterator var4 = serverURL.iterator();

         while(var4.hasNext()) {
            securityPassword = (String)var4.next();
            this.validateUri(securityPassword, issues, prefix + "." + "connection.serverUrl");
         }
      }

      String securityUser = null;
      securityPassword = null;
      if (this.conf.connection.useSecurity && SecurityMode.BASIC.equals(this.conf.connection.securityConfig.securityMode)) {
         try {
            securityUser = this.conf.connection.securityConfig.securityUser.get();
         } catch (StageException var14) {
            issues.add(this.context.createConfigIssue(ElasticsearchConnectionGroups.SECURITY.name(), prefix + "." + "connection.securityConfig.securityUser", Errors.ELASTICSEARCH_32, new Object[]{var14.getMessage(), var14}));
         }

         try {
            securityPassword = this.conf.connection.securityConfig.securityPassword.get();
         } catch (StageException var13) {
            issues.add(this.context.createConfigIssue(ElasticsearchConnectionGroups.SECURITY.name(), prefix + "." + "connection.securityConfig.securityPassword", Errors.ELASTICSEARCH_38, new Object[]{var13.getMessage(), var13}));
         }

         if (securityUser != null && securityPassword != null) {
            if (securityUser.isEmpty()) {
               issues.add(this.context.createConfigIssue(ElasticsearchConnectionGroups.SECURITY.name(), prefix + "." + "connection.securityConfig.securityUser", Errors.ELASTICSEARCH_20, new Object[0]));
            } else if (!securityUser.contains(":") && securityPassword.isEmpty()) {
               issues.add(this.context.createConfigIssue(ElasticsearchConnectionGroups.SECURITY.name(), prefix + "." + "connection.securityConfig.securityPassword", Errors.ELASTICSEARCH_39, new Object[0]));
            }
         } else {
            issues.add(this.context.createConfigIssue(ElasticsearchConnectionGroups.SECURITY.name(), prefix + "." + "connection.securityConfig.securityUser", Errors.ELASTICSEARCH_40, new Object[0]));
         }
      }

      if (!issues.isEmpty()) {
         return issues;
      } else {
         int numHosts = serverURL.size();
         HttpHost[] hosts = new HttpHost[numHosts];

         for(int i = 0; i < numHosts; ++i) {
            hosts[i] = HttpHost.create((String)serverURL.get(i));
         }

         RestClientBuilder restClientBuilder = RestClient.builder(hosts);

         try {
            Response response = null;
            if (this.conf.connection.useSecurity) {
               SSLContext sslContext = this.buildSSLContext(prefix, issues, restClientBuilder);
               if (!issues.isEmpty()) {
                  return issues;
               }

               restClientBuilder.setRequestConfigCallback((requestConfigBuilder) -> {
                  return requestConfigBuilder.setSocketTimeout(this.responseTimeoutMillis);
               });
               switch (this.conf.connection.securityConfig.securityMode) {
                  case BASIC:
                     this.restClient = restClientBuilder.setHttpClientConfigCallback((httpClientBuilder) -> {
                        return httpClientBuilder.setSSLContext(sslContext);
                     }).build();
                     break;
                  case AWSSIGV4:
                     AwsRegion awsRegion = this.conf.connection.securityConfig.awsRegion;
                     if (awsRegion == AwsRegion.OTHER && (this.conf.connection.securityConfig.endpoint == null || this.conf.connection.securityConfig.endpoint.isEmpty())) {
                        issues.add(this.context.createConfigIssue(ElasticsearchConnectionGroups.SECURITY.name(), prefix + "." + "connection.securityConfig.endpoint", Errors.ELASTICSEARCH_33, new Object[0]));
                        return issues;
                     }

                     HttpRequestInterceptor interceptor = AWSUtil.getAwsSigV4Interceptor("es", awsRegion, this.conf.connection.securityConfig.endpoint, this.conf.connection.securityConfig.awsAccessKeyId, this.conf.connection.securityConfig.awsSecretAccessKey);
                     this.restClient = restClientBuilder.setHttpClientConfigCallback((hacb) -> {
                        return hacb.setSSLContext(sslContext).addInterceptorLast(interceptor);
                     }).build();
               }

               response = this.restClient.performRequest("GET", "/", this.getAuthenticationHeader(securityUser, securityPassword));
            } else {
               this.restClient = restClientBuilder.build();
               response = this.restClient.performRequest("GET", "/", new Header[0]);
            }

            JsonElement version = null;
            String responseBody = this.readResponseBody(prefix, response, issues);
            JsonElement jsonResponse = this.parseResponseBody(prefix, responseBody, issues);
            if (jsonResponse != null && jsonResponse.isJsonObject()) {
               version = jsonResponse.getAsJsonObject().get("version");
            }

            if (version != null && version.isJsonObject() && version.getAsJsonObject().get("number") != null) {
               this.version = version.getAsJsonObject().get("number").getAsString();
               this.majorVersion = Integer.parseInt(this.version.split("\\.")[0]);
               LOG.info("ElasticSearch server version {} (major line {})", this.version, this.majorVersion);
            } else {
               LOG.error("Unable to determine ElasticSearch version");
               LOG.debug("Response from server: {}", responseBody);
            }
         } catch (ResponseException var16) {
            this.addHTTPResponseError(prefix, "connection.serverUrl", "/", var16.getResponse(), issues);
         } catch (Exception var17) {
            issues.add(this.context.createConfigIssue(ElasticsearchConnectionGroups.ELASTIC_SEARCH.name(), prefix + "." + "connection.serverUrl", Errors.ELASTICSEARCH_43, new Object[]{this.conf.createHostsString(), var17.getMessage(), var17}));
         }

         if (!issues.isEmpty()) {
            return issues;
         } else {
            this.addSniffer(hosts);
            return issues;
         }
      }
   }

   public void destroy() {
      try {
         if (this.sniffer != null) {
            this.sniffer.close();
         }

         if (this.restClient != null) {
            this.restClient.close();
         }
      } catch (IOException var2) {
         LOG.warn("Exception thrown while closing REST client: " + var2);
      }

   }

   private boolean addHTTPResponseError(String configPrefix, String failedConfig, String endpoint, Response response, List issues) {
      int statusCode = response.getStatusLine().getStatusCode();
      if (statusCode == 400) {
         issues.add(this.context.createConfigIssue(ElasticsearchConnectionGroups.ELASTIC_SEARCH.name(), configPrefix + "." + failedConfig, Errors.ELASTICSEARCH_44, new Object[]{endpoint}));
      } else if (statusCode == 401) {
         this.addAuthError(configPrefix, endpoint, issues, Errors.ELASTICSEARCH_09, Errors.ELASTICSEARCH_47);
      } else if (statusCode == 403) {
         this.addAuthError(configPrefix, endpoint, issues, Errors.ELASTICSEARCH_46, Errors.ELASTICSEARCH_48);
      } else {
         issues.add(this.context.createConfigIssue(ElasticsearchConnectionGroups.ELASTIC_SEARCH.name(), configPrefix + "." + "connection.serverUrl", Errors.ELASTICSEARCH_45, new Object[]{endpoint, statusCode, response.getStatusLine().getReasonPhrase()}));
      }

      return false;
   }

   private void addAuthError(String configPrefix, String endpoint, List issues, Errors error, Errors anonymousError) {
      if (this.conf.connection.useSecurity) {
         if (this.conf.connection.securityConfig.securityMode == SecurityMode.BASIC) {
            issues.add(this.context.createConfigIssue(ElasticsearchConnectionGroups.SECURITY.name(), configPrefix + "." + "connection.securityConfig.securityUser", error, new Object[]{this.conf.connection.securityConfig.securityUser.get(), endpoint}));
         } else {
            issues.add(this.context.createConfigIssue(ElasticsearchConnectionGroups.SECURITY.name(), configPrefix + "." + "connection.securityConfig.awsAccessKeyId", anonymousError, new Object[]{endpoint}));
         }
      } else {
         issues.add(this.context.createConfigIssue(ElasticsearchConnectionGroups.ELASTIC_SEARCH.name(), configPrefix + "." + "connection.useSecurity", anonymousError, new Object[]{endpoint}));
      }

   }

   public void validateQuery(String prefix, String index, String query, boolean isIncrementalMode, String offsetPlaceholder, String timeOffset, List issues) {
      if (issues.isEmpty()) {
         Header[] headers = this.conf.connection.useSecurity ? this.getAuthenticationHeader(this.conf.connection.securityConfig.securityUser.get(), this.conf.connection.securityConfig.securityPassword.get()) : new Header[0];
         String requestBody = this.prepareRequestBody(prefix, query, isIncrementalMode, offsetPlaceholder, timeOffset, issues);
         this.sendRequestAndValidateResponse(prefix, index, headers, requestBody, issues);
      }
   }

   private String prepareRequestBody(String configPrefix, String query, boolean isIncrementalMode, String offsetPlaceholder, String timeOffset, List issues) {
      String result = null;
      String body = query;
      if (isIncrementalMode) {
         String validatedTimeOffset = timeOffset;

         try {
            Long.parseLong(timeOffset);
         } catch (NumberFormatException var13) {
            validatedTimeOffset = '"' + timeOffset + '"';
         }

         body = query.replaceAll(offsetPlaceholder, validatedTimeOffset);
      }

      JsonObject json = null;

      try {
         json = JSON_PARSER.parse(body).getAsJsonObject();
      } catch (IllegalStateException | JsonSyntaxException var12) {
         issues.add(this.context.createConfigIssue(ElasticsearchConnectionGroups.ELASTIC_SEARCH.name(), configPrefix + "." + "query", Errors.ELASTICSEARCH_34, new Object[]{body, var12.getMessage(), var12}));
      }

      if (json != null) {
         Iterator var10 = (new HashSet(json.entrySet())).iterator();

         while(var10.hasNext()) {
            Map.Entry entry = (Map.Entry)var10.next();
            if (!((String)entry.getKey()).equals("query")) {
               json.remove((String)entry.getKey());
            }
         }

         result = GSON.toJson(json);
      }

      return result;
   }

   private void sendRequestAndValidateResponse(String configPrefix, String index, Header[] headers, String requestBody, List issues) {
      if (requestBody != null) {
         String endpoint = (String)Optional.ofNullable(index).filter((i) -> {
            return !i.trim().isEmpty();
         }).map((i) -> {
            return "/" + i;
         }).orElse("") + "/_validate/query";
         Response response = null;

         try {
            response = this.restClient.performRequest("POST", endpoint, Collections.emptyMap(), new StringEntity(requestBody, ContentType.APPLICATION_JSON), headers);
         } catch (ResponseException var9) {
            this.addHTTPResponseError(configPrefix, "query", endpoint, var9.getResponse(), issues);
         } catch (IOException var10) {
            issues.add(this.context.createConfigIssue(ElasticsearchConnectionGroups.ELASTIC_SEARCH.name(), configPrefix + "." + "connection.serverUrl", Errors.ELASTICSEARCH_43, new Object[]{this.conf.createHostsString(), var10.getMessage(), var10}));
         }

         String responseBody = this.readResponseBody(configPrefix, response, issues);
         this.validateResponseBody(configPrefix, requestBody, responseBody, issues);
      }
   }

   private String readResponseBody(String configPrefix, Response response, List issues) {
      if (response == null) {
         return null;
      } else {
         String responseBody = null;

         try {
            Scanner scanner = (new Scanner(response.getEntity().getContent())).useDelimiter("\\A");

            try {
               responseBody = scanner.hasNext() ? scanner.next() : "";
            } catch (Throwable var9) {
               if (scanner != null) {
                  try {
                     scanner.close();
                  } catch (Throwable var8) {
                     var9.addSuppressed(var8);
                  }
               }

               throw var9;
            }

            if (scanner != null) {
               scanner.close();
            }
         } catch (IOException var10) {
            issues.add(this.context.createConfigIssue(ElasticsearchConnectionGroups.ELASTIC_SEARCH.name(), configPrefix + "." + "connection.serverUrl", Errors.ELASTICSEARCH_42, new Object[]{var10}));
         }

         return responseBody;
      }
   }

   private void validateResponseBody(String configPrefix, String requestBody, String responseBody, List issues) {
      if (responseBody != null) {
         JsonElement json = this.parseResponseBody(configPrefix, responseBody, issues);
         if (json != null) {
            Boolean valid = this.extractValidPropertyValue(json);
            if (valid == null) {
               issues.add(this.context.createConfigIssue(ElasticsearchConnectionGroups.ELASTIC_SEARCH.name(), configPrefix + "." + "connection.serverUrl", Errors.ELASTICSEARCH_49, new Object[]{responseBody}));
            } else if (!valid) {
               issues.add(this.context.createConfigIssue(ElasticsearchConnectionGroups.ELASTIC_SEARCH.name(), configPrefix + "." + "query", Errors.ELASTICSEARCH_41, new Object[]{requestBody}));
            }
         }

      }
   }

   private JsonElement parseResponseBody(String configPrefix, String responseBody, List issues) {
      JsonElement json = null;

      try {
         json = JSON_PARSER.parse(responseBody);
      } catch (JsonSyntaxException var6) {
         issues.add(this.context.createConfigIssue(ElasticsearchConnectionGroups.ELASTIC_SEARCH.name(), configPrefix + "." + "connection.serverUrl", Errors.ELASTICSEARCH_49, new Object[]{responseBody, var6}));
      }

      return json;
   }

   private Boolean extractValidPropertyValue(JsonElement json) {
      Boolean valid = null;
      if (json.isJsonObject()) {
         JsonObject jsonObject = json.getAsJsonObject();
         if (jsonObject.has("valid")) {
            JsonElement validElement = jsonObject.get("valid");
            if (validElement.isJsonPrimitive()) {
               JsonPrimitive validPrimitive = validElement.getAsJsonPrimitive();
               if (validPrimitive.isBoolean()) {
                  valid = validPrimitive.getAsBoolean();
               }
            }
         }
      }

      return valid;
   }

   public Response performRequest(String method, String endpoint, Map params, HttpEntity entity, Header... headers) throws IOException {
      return this.restClient.performRequest(method, endpoint, params, entity, headers);
   }

   private void addSniffer(HttpHost[] hosts) {
      if (this.conf.clientSniff) {
         switch (hosts[0].getSchemeName()) {
            case "http":
               this.sniffer = Sniffer.builder(this.restClient).build();
               break;
            case "https":
               HostsSniffer hostsSniffer = new ElasticsearchHostsSniffer(this.restClient, ElasticsearchHostsSniffer.DEFAULT_SNIFF_REQUEST_TIMEOUT, Scheme.HTTPS);
               this.sniffer = Sniffer.builder(this.restClient).setHostsSniffer(hostsSniffer).build();
         }
      }

   }

   private SSLContext buildSSLContext(String prefix, List issues, RestClientBuilder restClientBuilder) throws IOException {
      SSLContext sslContext = null;

      try {
         String trustStorePath = this.conf.connection.securityConfig.sslTrustStorePath;
         if (this.conf.connection.securityConfig.enableSSL) {
            String trustStorePass = null;

            try {
               trustStorePass = this.conf.connection.securityConfig.sslTrustStorePassword.get();
            } catch (StageException var13) {
               issues.add(this.context.createConfigIssue(ElasticsearchConnectionGroups.SECURITY.name(), prefix + "." + "connection.securityConfig.sslTrustStorePassword", Errors.ELASTICSEARCH_31, new Object[]{var13.getMessage(), var13}));
            }

            if (issues.isEmpty() && StringUtils.isEmpty(trustStorePass)) {
               trustStorePass = null;
               issues.add(this.context.createConfigIssue(ElasticsearchConnectionGroups.SECURITY.name(), prefix + "." + "connection.securityConfig.sslTrustStorePassword", Errors.ELASTICSEARCH_10, new Object[0]));
            }

            Path path = Paths.get(trustStorePath);
            if (!Files.exists(path, new LinkOption[0])) {
               path = null;
               issues.add(this.context.createConfigIssue(ElasticsearchConnectionGroups.SECURITY.name(), prefix + "." + "connection.securityConfig.sslTrustStorePath", Errors.ELASTICSEARCH_11, new Object[]{trustStorePath}));
            }

            if (path != null && trustStorePass != null) {
               KeyStore keyStore = KeyStore.getInstance("jks");
               InputStream is = Files.newInputStream(path);

               try {
                  keyStore.load(is, trustStorePass.toCharArray());
               } catch (Throwable var14) {
                  if (is != null) {
                     try {
                        is.close();
                     } catch (Throwable var12) {
                        var14.addSuppressed(var12);
                     }
                  }

                  throw var14;
               }

               if (is != null) {
                  is.close();
               }

               sslContext = SSLContexts.custom().loadTrustMaterial(keyStore, null).build();
            } else {
               sslContext = null;
            }
         } else {
            sslContext = SSLContext.getDefault();
         }
      } catch (KeyStoreException | NoSuchAlgorithmException | KeyManagementException | CertificateException | IOException var15) {
         issues.add(this.context.createConfigIssue(ElasticsearchConnectionGroups.SECURITY.name(), prefix + "." + "connection.securityConfig.sslTrustStorePath", Errors.ELASTICSEARCH_12, new Object[]{Optional.ofNullable(var15.getMessage()).orElse("no details provided"), var15}));
      }

      return sslContext;
   }

   private void validateUri(String uri, List issues, String configName) {
      Matcher matcher = URI_PATTERN.matcher(uri);
      if (!matcher.matches()) {
         issues.add(this.getContext().createConfigIssue(ElasticsearchConnectionGroups.ELASTIC_SEARCH.name(), configName, Errors.ELASTICSEARCH_07, new Object[]{uri}));
      } else if (matcher.group(3) != null) {
         int port = Integer.parseInt(matcher.group(3));
         if (port < 0 || port > 65535) {
            issues.add(this.getContext().createConfigIssue(ElasticsearchConnectionGroups.ELASTIC_SEARCH.name(), configName, Errors.ELASTICSEARCH_08, new Object[]{port}));
         }
      }

   }

   public Header[] getAuthenticationHeader(String securityUser, String securityPassword) {
      if (this.conf.connection.useSecurity && !this.conf.connection.securityConfig.securityMode.equals(SecurityMode.AWSSIGV4)) {
         String securityData = securityUser.contains(":") ? securityUser : securityUser.concat(":").concat(securityPassword);
         byte[] credentials = securityData.getBytes();
         return (Header[])Collections.singletonList(new BasicHeader("Authorization", "Basic " + Base64.encodeBase64String(credentials))).toArray(new Header[1]);
      } else {
         return new Header[0];
      }
   }

   public int getResponseTimeoutMillis() {
      return this.responseTimeoutMillis;
   }

   private Stage.Context getContext() {
      return this.context;
   }

   public String getVersion() {
      return this.version;
   }

   public int getMajorVersion() {
      return this.majorVersion;
   }

   static {
      GSON = (new GsonBuilder()).setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES).create();
   }
}
