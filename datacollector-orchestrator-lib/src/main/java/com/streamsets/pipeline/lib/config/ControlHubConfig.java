package com.streamsets.pipeline.lib.config;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.ControlHubErrors;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.http.GrizzlyClientCustomizer;
import com.streamsets.pipeline.lib.orchestrator.connection.OrchestratorConnection;
import com.streamsets.pipeline.lib.orchestrator.connection.OrchestratorConnectionGroups;
import com.streamsets.pipeline.lib.startJob.Groups;
import com.streamsets.pipeline.lib.startJob.StartJobErrors;
import com.streamsets.pipeline.stage.connection.OrchestratorConnectionUtils;
import com.streamsets.pipeline.stage.processor.controlHub.HttpClientConfigBean;
import java.net.MalformedURLException;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.Entity;
import javax.ws.rs.core.Feature;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.Status;
import org.glassfish.jersey.client.ClientConfig;
import org.glassfish.jersey.grizzly.connector.GrizzlyConnectorProvider;
import org.glassfish.jersey.logging.LoggingFeature;

public class ControlHubConfig {
   public static final String REQUEST_LOGGER_NM = "com.streamsets.http.RequestLogger";
   private static final Logger REQUEST_LOGGER = Logger.getLogger("com.streamsets.http.RequestLogger");
   public static final String ALLOW_API_USER_CREDENTIALS = "com.streamsets.pipeline.stage.orchestration.schApiUserCredentials.enabled";
   public static final String X_APP_AUTH_TOKEN = "X-SS-App-Auth-Token";
   public static final String X_APP_COMPONENT_ID = "X-SS-App-Component-Id";
   public static final String X_SS_REST_CALL = "X-SS-REST-CALL";
   public static final String X_REQUESTED_BY = "X-Requested-By";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_ORCHESTRATOR",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "#0",
      displayPosition = 1
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public OrchestratorConnection connection;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Max Number Of Tries",
      defaultValue = "10",
      description = "Maximum number of times to submit a Control Hub request",
      displayPosition = 140,
      displayMode = DisplayMode.ADVANCED,
      min = 1L,
      max = 25L,
      group = "#2"
   )
   public int numberOfRetries = 10;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Retry Interval (ms)",
      defaultValue = "10000",
      description = "Milliseconds to wait before resubmitting a Control Hub request",
      displayPosition = 150,
      displayMode = DisplayMode.ADVANCED,
      min = 1000L,
      max = 20000L,
      group = "#2"
   )
   public int retryInterval = 10000;
   @ConfigDefBean(
      groups = {"#2", "#3", "#4", "#5"}
   )
   public HttpClientConfigBean client = new HttpClientConfigBean();
   private ClientBuilder userAuthClientBuilder;
   private ClientBuilder clientBuilder;
   private ELVars baseUrlVars;
   private ELEval baseUrlEval;
   private String resolvedBaseUrl = null;

   private ClientBuilder createClientBuilder(boolean hasTlsConfigs, boolean hastHttpProxyConfigs) {
      ClientConfig clientConfig = (new ClientConfig()).property("jersey.config.client.connectTimeout", this.client.connectTimeoutMillis).property("jersey.config.client.readTimeout", this.client.readTimeoutMillis).property("jersey.config.client.async.threadPoolSize", this.client.numThreads);
      if (hastHttpProxyConfigs) {
         clientConfig = clientConfig.connectorProvider(new GrizzlyConnectorProvider(new GrizzlyClientCustomizer(true, this.connection.proxy.username.get().isEmpty() ? null : this.connection.proxy.username.get(), this.connection.proxy.password.get().isEmpty() ? null : this.connection.proxy.password.get())));
      }

      ClientBuilder clientBuilder = ClientBuilder.newBuilder().withConfig(clientConfig);
      if (hasTlsConfigs) {
         clientBuilder.sslContext(this.connection.tlsConfig.getSslContext());
      }

      clientBuilder.register(new SchCsrfProtectionFilter("orchestration"));
      return clientBuilder;
   }

   public boolean init(Stage.Context context, List issues) {
      return this.init(context, issues, true);
   }

   public boolean init(Stage.Context context, List issues, boolean addUserAuthInjectionFilter) {
      this.connection.init(context, "HTTP", "conf.controlHubConfig.connection.", issues);
      boolean ok;
      if (!issues.isEmpty()) {
         ok = false;
      } else {
         ok = this.connection.tlsConfig.init(context, "CONTROL_HUB", "conf.controlHubConfig.connection.tlsConfig", issues);
      }

      this.baseUrlVars = context.createELVars();
      this.baseUrlEval = context.createELEval("baseUrl");
      if (ok) {
         this.userAuthClientBuilder = this.createClientBuilder(this.connection.tlsConfig.tlsEnabled, this.connection.useProxy);
         this.clientBuilder = this.createClientBuilder(this.connection.tlsConfig.tlsEnabled, this.connection.useProxy);
         switch (this.connection.authenticationType) {
            case USER_PASSWORD:
               if (addUserAuthInjectionFilter) {
                  this.clientBuilder.register(new UserAuthInjectionFilter(() -> {
                     return this.getUserAuthToken();
                  }));
               }
               break;
            case API_USER_CREDENTIALS:
               final Map headers = ImmutableMap.of("X-SS-App-Component-Id".toLowerCase(), this.connection.componentId.get(), "X-SS-App-Auth-Token".toLowerCase(), this.connection.authToken.get(), "X-Requested-By".toLowerCase(), "orchestration-stage", "X-SS-REST-CALL".toLowerCase(), "true");
               if (!context.getConfiguration().get("com.streamsets.pipeline.stage.orchestration.schApiUserCredentials.enabled", false)) {
                  Stage.ConfigIssue issue = context.createConfigIssue(Groups.JOB.name(), "conf.controlHubConfig.connection.authenticationType", StartJobErrors.START_JOB_09, new Object[0]);
                  issues.add(issue);
               } else {
                  this.clientBuilder.register(new ApiCredentialsInjector(headers));
                  this.clientBuilder.register(new MovedDpmJerseyClientFilter(new DpmClientInfo() {
                     public String getDpmBaseUrl() {
                        return ControlHubConfig.this.getResolvedUrl();
                     }

                     public Map getHeaders() {
                        return headers;
                     }

                     public void setDpmBaseUrl(String dpmBaseUrl) {
                        ControlHubConfig.this.resolvedBaseUrl = dpmBaseUrl;
                     }
                  }));
               }
         }

         if (issues.isEmpty()) {
            ok = this.checkUserAuthentication(context, issues);
         }
      }

      if (ok && this.client.requestLoggingConfig.enableRequestLogging) {
         Feature feature = new LoggingFeature(REQUEST_LOGGER, Level.parse(this.client.requestLoggingConfig.logLevel), this.client.requestLoggingConfig.verbosity, this.client.requestLoggingConfig.maxEntitySize);
         this.clientBuilder = (ClientBuilder)this.clientBuilder.register(feature);
      }

      return ok;
   }

   boolean checkUserAuthentication(Stage.Context context, List issues) {
      Response response = null;
      String fieldName = null;
      ControlHubErrors wrongCredentialsError = null;
      String baseUrl = null;

      try {
         baseUrl = OrchestratorConnectionUtils.getResolvedBaseUrl(this.getResolvedUrl());
      } catch (MalformedURLException var9) {
         issues.add(context.createConfigIssue(OrchestratorConnectionGroups.CREDENTIALS.name(), "conf.controlHubConfig.connection.baseUrl", ControlHubErrors.CONTROL_HUB_15, new Object[]{this.resolvedBaseUrl, var9}));
      }

      if (issues.isEmpty()) {
         try {
            switch (this.connection.authenticationType) {
               case USER_PASSWORD:
                  fieldName = "conf.controlHubConfig.connection.password";
                  wrongCredentialsError = ControlHubErrors.CONTROL_HUB_08;
                  Map loginJson = new HashMap();
                  loginJson.put("userName", this.connection.username.get());
                  loginJson.put("password", this.connection.password.get());
                  response = this.getUserAuthClientBuilder().build().target(baseUrl + "security/public-rest/v1/authentication/login").request().post(Entity.json(loginJson));
                  break;
               case API_USER_CREDENTIALS:
                  fieldName = "conf.controlHubConfig.connection.authToken";
                  wrongCredentialsError = ControlHubErrors.CONTROL_HUB_02;
                  response = this.clientBuilder.build().target(baseUrl + "rest/v1/server/info").request().get();
            }

            if (response == null) {
               issues.add(context.createConfigIssue(OrchestratorConnectionGroups.CREDENTIALS.name(), fieldName, ControlHubErrors.CONTROL_HUB_01, new Object[]{response.getStatus(), response.readEntity(String.class)}));
            } else if (response.getStatus() != Status.OK.getStatusCode()) {
               issues.add(context.createConfigIssue(OrchestratorConnectionGroups.CREDENTIALS.name(), fieldName, wrongCredentialsError, new Object[]{response.getStatus(), response.readEntity(String.class)}));
            }
         } catch (Exception var8) {
            issues.add(context.createConfigIssue(OrchestratorConnectionGroups.CREDENTIALS.name(), fieldName, ControlHubErrors.CONTROL_HUB_06, new Object[]{var8.toString()}));
         }
      }

      return issues.isEmpty();
   }

   public ClientBuilder getClientBuilder() {
      return this.clientBuilder;
   }

   @VisibleForTesting
   ClientBuilder getUserAuthClientBuilder() {
      return this.userAuthClientBuilder;
   }

   private String getUserAuthToken() {
      return this.getUserAuthToken(this.getResolvedUrl());
   }

   public String getUserAuthToken(String baseUrl) {
      Response response = null;

      String var4;
      try {
         Map loginJson = new HashMap();
         loginJson.put("userName", this.connection.username.get());
         loginJson.put("password", this.connection.password.get());
         response = this.getUserAuthClientBuilder().build().target(baseUrl + "security/public-rest/v1/authentication/login").request().post(Entity.json(loginJson));
         if (response.getStatus() != Status.OK.getStatusCode()) {
            throw new StageException(StartJobErrors.START_JOB_01, new Object[]{response.getStatus(), response.readEntity(String.class)});
         }

         var4 = response.getHeaderString("X-SS-User-Auth-Token");
      } finally {
         if (response != null) {
            response.close();
         }

      }

      return var4;
   }

   public String getResolvedUrl() throws ELEvalException {
      if (this.resolvedBaseUrl == null) {
         this.resolvedBaseUrl = OrchestratorConnectionUtils.generateResolvedUrl(this.baseUrlVars, this.baseUrlEval, this.connection.baseUrl);
      }

      return this.resolvedBaseUrl;
   }

   public String getResolvedUrl(Record record) throws ELEvalException {
      RecordEL.setRecordInContext(this.baseUrlVars, record);
      TimeEL.setCalendarInContext(this.baseUrlVars, Calendar.getInstance());
      TimeNowEL.setTimeNowInContext(this.baseUrlVars, new Date());
      return (String)this.baseUrlEval.eval(this.baseUrlVars, this.connection.baseUrl, String.class);
   }

   static {
      REQUEST_LOGGER.setLevel(Level.ALL);
   }
}
