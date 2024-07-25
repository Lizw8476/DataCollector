package com.streamsets.pipeline.lib;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.Stage;
import java.net.URI;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Iterator;
import java.util.List;
import java.util.TimeZone;
import org.apache.http.HttpResponse;
import org.apache.http.client.methods.HttpUriRequest;
import org.apache.http.client.methods.RequestBuilder;
import org.apache.http.entity.ContentType;
import org.apache.http.entity.StringEntity;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClientBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AzureUtils {
   private static final Logger LOG = LoggerFactory.getLogger(AzureUtils.class);
   private static final String REQUEST_TYPE_PATCH = "PATCH";
   private static final String PARTNER_ID = "89353133-d656-5f71-98e4-4b55bb468a02";
   private static final String AUTHORIZATION_VERSION = "2017-11-09";
   private static final String PARTNER_TAGGING_URI_PATH = "/names/0";
   private static final String PARTNER_TAGGING_COMP = "partners";
   private static final String PARTNER_TAGGING_RESTYPE = "service";
   public static final String ADLS_USER_AGENT_STRING_KEY = "fs.azure.user.agent.prefix";
   public static final String OAUTH_AUTHORIZATION = "Bearer %s";

   private AzureUtils() {
   }

   public static String buildUserAgentString(Stage.Context context) {
      return String.format("APN/1.0 streamsets/1.0 datacollector/%s", context.getEnvironmentVersion());
   }

   public static void sendPartnerTaggingRequest(String accountFQDN, String key) {
      sendPartnerTaggingRequest(accountFQDN, key, false);
   }

   public static void sendPartnerTaggingRequest(String accountFQDN, String key, boolean isOauth) {
      accountFQDN = accountFQDN.replace(".dfs.core.windows.net", ".blob.core.windows.net");

      try {
         CloseableHttpClient httpClient = HttpClientBuilder.create().build();

         try {
            LOG.debug("Sending partner tagging request");
            DateFormat dateFormat = new SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss");
            dateFormat.setTimeZone(TimeZone.getTimeZone("UTC"));
            String xMsDate = dateFormat.format(Calendar.getInstance(TimeZone.getTimeZone("UTC")).getTime()).concat(" GMT");
            String authKey;
            if (isOauth) {
               authKey = String.format("Bearer %s", key);
            } else {
               String canonicalizedHeaders = getCanonicalizedHeaders(xMsDate);
               String canonicalizedResource = getCanonicalizedResource(accountFQDN);
               authKey = String.format("SharedKey %s:%s", accountFQDN, getSharedKeySignature(key, canonicalizedHeaders, canonicalizedResource));
            }

            HttpUriRequest request = RequestBuilder.create("PATCH").setUri(String.format("https://%s/?restype=%s&comp=%s", accountFQDN, "service", "partners")).setEntity(new StringEntity("{\"op\": \"add\", \"path\": \"/names/0\", \"value\": \"streamsets\"}", ContentType.APPLICATION_JSON)).addHeader("x-ms-date", xMsDate).addHeader("x-ms-partner-id", "89353133-d656-5f71-98e4-4b55bb468a02").addHeader("x-ms-version", "2017-11-09").addHeader("Authorization", authKey).build();
            HttpResponse response = httpClient.execute(request);
            if (response.getStatusLine().getStatusCode() == 202) {
               LOG.debug("Successfully performed partner tagging request");
            } else {
               LOG.warn("Failed to execute partner tagging request with status: {}. Reason: {}", response.getStatusLine().getStatusCode(), response.getStatusLine().getReasonPhrase());
            }
         } catch (Throwable var10) {
            if (httpClient != null) {
               try {
                  httpClient.close();
               } catch (Throwable var9) {
                  var10.addSuppressed(var9);
               }
            }

            throw var10;
         }

         if (httpClient != null) {
            httpClient.close();
         }
      } catch (Exception var11) {
         LOG.warn("Exception thrown when sending partner tagging request.", var11);
      }

   }

   private static String getCanonicalizedHeaders(String xMsDate) {
      return String.format("x-ms-date:%s%nx-ms-partner-id:%s%nx-ms-version:%s%n", xMsDate, "89353133-d656-5f71-98e4-4b55bb468a02", "2017-11-09");
   }

   private static String getCanonicalizedResource(String accountName) {
      return String.format("/%s%s\ncomp:%s\nrestype:%s\n", accountName, "/names/0", "partners", "service");
   }

   private static String getSharedKeySignature(String accountKey, String canonicalizedHeaders, String canonicalizedResource) throws NoSuchAlgorithmException, InvalidKeyException {
      SharedKeySignatureCalculatorImpl.Builder sharedKeySignatureBuilder = new SharedKeySignatureCalculatorImpl.Builder();
      sharedKeySignatureBuilder.setVerb("PATCH");
      sharedKeySignatureBuilder.setCanonicalizedHeaders(canonicalizedHeaders);
      sharedKeySignatureBuilder.setCanonicalizedResource(canonicalizedResource);
      SharedKeySignatureCalculator sharedKeySignature = sharedKeySignatureBuilder.build();
      return sharedKeySignature.getSignature(accountKey);
   }

   public static List updateConfigsForConnections(List configs, String prefix) {
      List configsToRemove = new ArrayList();
      List configsToAdd = new ArrayList();
      Iterator var4 = configs.iterator();

      while(var4.hasNext()) {
         Config config = (Config)var4.next();
         if (config.getName().equals(prefix + "dataLakeConfig.accountFQDN")) {
            configsToRemove.add(config);
            configsToAdd.add(new Config(prefix + "dataLakeConfig.connection.accountFQDN", config.getValue()));
         } else if (config.getName().equals(prefix + "dataLakeConfig.storageContainer")) {
            configsToRemove.add(config);
            configsToAdd.add(new Config(prefix + "dataLakeConfig.connection.storageContainer", config.getValue()));
         } else {
            String tenantId;
            if (config.getName().equals(prefix + "dataLakeConfig.authMethod")) {
               tenantId = config.getValue().equals("OAUTH") ? "CLIENT" : "SHARED_KEY";
               configsToRemove.add(config);
               configsToAdd.add(new Config(prefix + "dataLakeConfig.connection.authMethod", tenantId));
            } else if (config.getName().equals(prefix + "dataLakeConfig.clientId")) {
               configsToRemove.add(config);
               configsToAdd.add(new Config(prefix + "dataLakeConfig.connection.clientId", config.getValue()));
            } else if (config.getName().equals(prefix + "dataLakeConfig.clientKey")) {
               configsToRemove.add(config);
               configsToAdd.add(new Config(prefix + "dataLakeConfig.connection.clientKey", config.getValue()));
            } else if (config.getName().equals(prefix + "dataLakeConfig.accountKey")) {
               configsToRemove.add(config);
               configsToAdd.add(new Config(prefix + "dataLakeConfig.connection.accountKey", config.getValue()));
            } else if (config.getName().equals(prefix + "dataLakeConfig.secureConnection")) {
               configsToRemove.add(config);
               configsToAdd.add(new Config(prefix + "dataLakeConfig.connection.secureConnection", config.getValue()));
            } else if (config.getName().equals(prefix + "dataLakeConfig.authTokenEndpoint")) {
               tenantId = "";
               configsToRemove.add(config);

               try {
                  URI msftUrl = new URI(config.getValue().toString());
                  String path = msftUrl.getPath();
                  if (path.contains("/oauth2/token")) {
                     tenantId = path.split("/oauth2/token")[0].substring(1);
                  }

                  configsToAdd.add(new Config(prefix + "dataLakeConfig.connection.tenantId", tenantId));
               } catch (Exception var9) {
                  configsToAdd.add(new Config(prefix + "dataLakeConfig.connection.tenantId", ""));
               }
            }
         }
      }

      configs.removeAll(configsToRemove);
      configs.addAll(configsToAdd);
      return configs;
   }
}
