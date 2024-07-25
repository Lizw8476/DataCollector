package com.streamsets.datacollector.cli.sch;

import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.io.DataStore;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.restapi.bean.DPMInfoJson;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.Entity;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.GenericType;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.Status;
import org.apache.commons.configuration2.PropertiesConfiguration;
import org.apache.commons.configuration2.builder.BuilderParameters;
import org.apache.commons.configuration2.builder.FileBasedConfigurationBuilder;
import org.apache.commons.configuration2.builder.fluent.Parameters;
import org.apache.commons.configuration2.builder.fluent.PropertiesBuilderParameters;
import org.apache.commons.configuration2.convert.DefaultListDelimiterHandler;
import org.apache.commons.configuration2.ex.ConfigurationException;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;
import org.glassfish.jersey.client.filter.CsrfProtectionFilter;

public class SchAdmin {
   private static final String APP_TOKEN_FILE = "application-token.txt";
   private static final String APP_TOKEN_FILE_PROP_VAL = "@application-token.txt@";

   public static String enableDPM(DPMInfoJson dpmInfo, Context context) throws IOException {
      Utils.checkNotNull(dpmInfo, "DPMInfo");
      boolean tokenUpdated = false;
      boolean dpmPropUpdated = false;
      String dpmBaseURL = normalizeDpmBaseURL(dpmInfo.getBaseURL());
      String currentDPMBaseURL = context.configuration.get("dpm.base.url", "");
      String currentAppAuthToken = context.configuration.get("dpm.appAuthToken", "").trim();
      String componentType = context.configuration.get("dpm.componentType", "dc").trim();
      if (!currentDPMBaseURL.equals(dpmBaseURL) || currentAppAuthToken.length() == 0) {
         String userAuthToken = retrieveUserToken(dpmBaseURL, dpmInfo.getUserID(), dpmInfo.getUserPassword());
         if (!componentType.equals("dc") && !isValidComponentType(dpmBaseURL, userAuthToken, componentType)) {
            throw new RuntimeException(Utils.format("Control Hub Instance: {} doesn't support component type: {}.", new Object[]{dpmBaseURL, componentType}));
         }

         Response response = null;

         String appAuthToken;
         try {
            Map newComponentJson = new HashMap();
            newComponentJson.put("organization", dpmInfo.getOrganization());
            newComponentJson.put("componentType", componentType);
            newComponentJson.put("numberOfComponents", 1);
            newComponentJson.put("active", true);
            response = ((WebTarget)ClientBuilder.newClient().target(dpmBaseURL + "/security/rest/v1/organization/" + dpmInfo.getOrganization() + "/components").register(new CsrfProtectionFilter("CSRF"))).request().header("X-SS-User-Auth-Token", userAuthToken).put(Entity.json(newComponentJson));
            if (response.getStatus() != Status.CREATED.getStatusCode()) {
               throw new RuntimeException(Utils.format("DPM Create Application Token failed, status code '{}': {}", new Object[]{response.getStatus(), response.readEntity(String.class)}));
            }

            List newComponent = (List)response.readEntity(new GenericType() {
            });
            if (newComponent.size() <= 0) {
               throw new RuntimeException("DPM Create Application Token failed: No token data from DPM Server.");
            }

            appAuthToken = (String)((Map)newComponent.get(0)).get("fullAuthToken");
         } finally {
            if (response != null) {
               response.close();
            }

            logout(dpmBaseURL, userAuthToken);
         }

         tokenUpdated = updateTokenFile(context, appAuthToken);
      }

      dpmPropUpdated = updateDpmProperties(context, dpmBaseURL, dpmInfo.getLabels(), true);
      return tokenUpdated + "<>" + dpmPropUpdated;
   }

   static void disableDPM(String username, String password, String organizationId, Context context) throws IOException {
      String dpmBaseURL = normalizeDpmBaseURL(context.configuration.get("dpm.base.url", ""));
      String userToken = retrieveUserToken(dpmBaseURL, username, password);

      try {
         disableDPM(userToken, organizationId, context);
      } finally {
         logout(dpmBaseURL, userToken);
      }

   }

   public static void disableDPM(String userAuthToken, String organizationId, Context context) throws IOException {
      if (!context.runtimeInfo.isDPMEnabled()) {
         throw new RuntimeException("disableDPM is supported only when DPM is enabled");
      } else {
         String dpmBaseURL = normalizeDpmBaseURL(context.configuration.get("dpm.base.url", ""));
         String componentId = context.runtimeInfo.getId();
         Response response = null;

         try {
            response = ((WebTarget)ClientBuilder.newClient().target(dpmBaseURL + "/security/rest/v1/organization/" + organizationId + "/components/deactivate").register(new CsrfProtectionFilter("CSRF"))).request().header("X-SS-User-Auth-Token", userAuthToken).header("X-Requested-By", true).post(Entity.json(ImmutableList.of(componentId)));
            if (response.getStatus() != Status.OK.getStatusCode()) {
               throw new RuntimeException(Utils.format(" Deactivate Data Collector System Component from DPM failed, status code '{}': {}", new Object[]{response.getStatus(), response.readEntity(String.class)}));
            }
         } finally {
            if (response != null) {
               response.close();
            }

         }

         try {
            response = ((WebTarget)ClientBuilder.newClient().target(dpmBaseURL + "/security/rest/v1/organization/" + organizationId + "/components/delete").register(new CsrfProtectionFilter("CSRF"))).request().header("X-SS-User-Auth-Token", userAuthToken).header("X-Requested-By", true).post(Entity.json(ImmutableList.of(componentId)));
            if (response.getStatus() != Status.OK.getStatusCode()) {
               throw new RuntimeException(Utils.format(" Deactivate Data Collector System Component from DPM failed, status code '{}': {}", new Object[]{response.getStatus(), response.readEntity(String.class)}));
            }
         } finally {
            if (response != null) {
               response.close();
            }

         }

         try {
            response = ((WebTarget)ClientBuilder.newClient().target(dpmBaseURL + "/jobrunner/rest/v1/sdc/" + componentId).register(new CsrfProtectionFilter("CSRF"))).request().header("X-SS-User-Auth-Token", userAuthToken).header("X-Requested-By", true).delete();
            if (response.getStatus() != Status.OK.getStatusCode()) {
               throw new RuntimeException(Utils.format("Delete from DPM Job Runner SDC list failed, status code '{}': {}", new Object[]{response.getStatus(), response.readEntity(String.class)}));
            }
         } finally {
            if (response != null) {
               response.close();
            }

         }

         updateTokenFile(context, "");
         updateDpmProperties(context, dpmBaseURL, null, false);
      }
   }

   private static String normalizeDpmBaseURL(String url) {
      if (url.endsWith("/")) {
         url = url.substring(0, url.length() - 1);
      }

      return url;
   }

   private static String retrieveUserToken(String url, String username, String password) {
      Response response = null;

      try {
         Map loginJson = new HashMap();
         loginJson.put("userName", username);
         loginJson.put("password", password);
         response = ((WebTarget)ClientBuilder.newClient().target(url + "/security/public-rest/v1/authentication/login").register(new CsrfProtectionFilter("CSRF"))).request().post(Entity.json(loginJson));
         if (response.getStatus() != Status.OK.getStatusCode()) {
            throw new RuntimeException(Utils.format("DPM Login failed, status code '{}': {}", new Object[]{response.getStatus(), response.readEntity(String.class)}));
         }
      } finally {
         if (response != null) {
            response.close();
         }

      }

      return response.getHeaderString("X-SS-User-Auth-Token");
   }

   private static boolean isValidComponentType(String url, String userAuthToken, String componentType) {
      Response response = null;

      try {
         response = ((WebTarget)ClientBuilder.newClient().target(url + "/security/rest/v1/componentTypes").register(new CsrfProtectionFilter("CSRF"))).request().header("X-SS-User-Auth-Token", userAuthToken).get();
         if (response.getStatus() == Status.OK.getStatusCode()) {
            String componentTypesStr = (String)response.readEntity(String.class);
            boolean var5 = componentTypesStr.contains(componentType);
            return var5;
         }
      } finally {
         if (response != null) {
            response.close();
         }

      }

      return false;
   }

   private static void logout(String dpmBaseURL, String userAuthToken) {
      Response response = null;

      try {
         response = ((WebTarget)ClientBuilder.newClient().target(dpmBaseURL + "/security/_logout").register(new CsrfProtectionFilter("CSRF"))).request().header("X-SS-User-Auth-Token", userAuthToken).cookie("SS-SSO-LOGIN", userAuthToken).get();
      } finally {
         if (response != null) {
            response.close();
         }

      }

   }

   private static boolean updateTokenFile(Context context, String appAuthToken) throws IOException {
      boolean updated = false;
      File tokenFile = context.tokenFilePath == null ? new File(context.runtimeInfo.getConfigDir(), "application-token.txt") : new File(context.tokenFilePath);
      DataStore dataStore = new DataStore(tokenFile);

      try {
         OutputStream os = dataStore.getOutputStream();

         try {
            IOUtils.write(appAuthToken, os);
            dataStore.commit(os);
            updated = true;
         } catch (Throwable var13) {
            if (os != null) {
               try {
                  os.close();
               } catch (Throwable var12) {
                  var13.addSuppressed(var12);
               }
            }

            throw var13;
         }

         if (os != null) {
            os.close();
         }
      } finally {
         dataStore.release();
      }

      return updated;
   }

   private static boolean updateDpmProperties(Context context, String dpmBaseURL, List labels, boolean enableSch) {
      boolean updated = false;
      if (!context.skipUpdatingDpmProperties) {
         try {
            FileBasedConfigurationBuilder builder = (new FileBasedConfigurationBuilder(PropertiesConfiguration.class)).configure(new BuilderParameters[]{(BuilderParameters)((PropertiesBuilderParameters)((PropertiesBuilderParameters)((PropertiesBuilderParameters)(new Parameters()).properties().setFileName(context.runtimeInfo.getConfigDir() + "/dpm.properties")).setThrowExceptionOnMissing(true)).setListDelimiterHandler(new DefaultListDelimiterHandler(';'))).setIncludesAllowed(false)});
            PropertiesConfiguration config = (PropertiesConfiguration)builder.getConfiguration();
            config.setProperty("dpm.enabled", Boolean.toString(enableSch));
            config.setProperty("dpm.base.url", dpmBaseURL);
            config.setProperty("dpm.appAuthToken", "@application-token.txt@");
            if (labels != null && labels.size() > 0) {
               config.setProperty("dpm.remote.control.job.labels", StringUtils.join(labels, ','));
            } else {
               config.setProperty("dpm.remote.control.job.labels", "");
            }

            builder.save();
            updated = true;
         } catch (ConfigurationException var7) {
            throw new RuntimeException(Utils.format("Updating dpm.properties file failed: {}", new Object[]{var7.getMessage()}), var7);
         }
      }

      return updated;
   }

   public static class Context {
      private RuntimeInfo runtimeInfo;
      private Configuration configuration;
      private boolean skipUpdatingDpmProperties;
      private String tokenFilePath;

      public Context(RuntimeInfo runtimeInfo, Configuration configuration) {
         this(runtimeInfo, configuration, false, null);
      }

      public Context(RuntimeInfo runtimeInfo, Configuration configuration, boolean skipUpdatingDpmProperties, String tokenFilePath) {
         this.runtimeInfo = runtimeInfo;
         this.configuration = configuration;
         this.skipUpdatingDpmProperties = skipUpdatingDpmProperties;
         this.tokenFilePath = tokenFilePath;
      }
   }
}
