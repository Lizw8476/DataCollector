package com.streamsets.pipeline.stage.connection;

import com.google.common.collect.ImmutableMap;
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
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.lib.ControlHubErrors;
import com.streamsets.pipeline.lib.config.ApiCredentialsInjector;
import com.streamsets.pipeline.lib.http.Errors;
import com.streamsets.pipeline.lib.http.GrizzlyClientCustomizer;
import com.streamsets.pipeline.lib.orchestrator.connection.OrchestratorConnection;
import com.streamsets.pipeline.lib.orchestrator.connection.OrchestratorConnectionGroups;
import com.streamsets.pipeline.lib.startJob.Groups;
import com.streamsets.pipeline.lib.startJob.StartJobErrors;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.Entity;
import javax.ws.rs.core.Response;
import javax.ws.rs.core.Response.Status;
import org.apache.commons.lang.StringUtils;
import org.glassfish.jersey.client.ClientConfig;
import org.glassfish.jersey.grizzly.connector.GrizzlyConnectorProvider;

@StageDef(
   version = 1,
   label = "Orchestrator Connection Verifier",
   description = "Verifies connections for Orchestrator stages",
   upgraderDef = "upgrader/OrchestratorConnectionVerifier.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(OrchestratorConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_ORCHESTRATOR",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class OrchestratorConnectionVerifier extends ConnectionVerifier {
   public static final String LOGIN_URL = "security/public-rest/v1/authentication/login";
   public static final String SERVER_INFO_URL = "rest/v1/server/info";
   private static final String CONNECTION_PATH = "conf.controlHubConfig.connection";
   private static final String AUTHENTICATION_TYPE_PATH = "conf.controlHubConfig.connection.authenticationType";
   private static final String PROXY_URI_PATH = "conf.controlHubConfig.connection.proxy.uri";
   private static final String TLS_CONFIG_PATH = "conf.controlHubConfig.connection.tlsConfig";
   private static final String USERNAME_PATH = "conf.controlHubConfig.connection.username";
   private static final String AUTH_TOKEN_PATH = "conf.controlHubConfig.connection.authToken";
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_ORCHESTRATOR",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "JOB",
      displayPosition = -500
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

   protected List initConnection() {
      List issues = new ArrayList();
      this.connection.tlsConfig.init(this.getContext(), OrchestratorConnectionGroups.JOB.name(), "conf.controlHubConfig.connection.tlsConfig", issues);
      if (issues.isEmpty() && this.connection.useProxy && !StringUtils.isEmpty(this.connection.proxy.uri)) {
         try {
            (new URI(this.connection.proxy.uri)).toURL();
         } catch (MalformedURLException | URISyntaxException var3) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(OrchestratorConnectionGroups.HTTP.name(), "conf.controlHubConfig.connection.proxy.uri", Errors.HTTP_13, new Object[]{var3.toString()}));
         }
      }

      if (issues.isEmpty()) {
         this.checkControlHubCredentials(issues);
      }

      return issues;
   }

   private void checkControlHubCredentials(List issues) {
      Response response = null;
      String authenticationField = "conf.controlHubConfig.connection";
      String baseUrl = null;

      try {
         baseUrl = OrchestratorConnectionUtils.getResolvedBaseUrl(OrchestratorConnectionUtils.formatUrl(this.connection.baseUrl));
      } catch (MalformedURLException var9) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(OrchestratorConnectionGroups.CREDENTIALS.name(), "conf.controlHubConfig.connection.baseUrl", ControlHubErrors.CONTROL_HUB_15, new Object[]{this.connection.baseUrl, var9}));
      }

      if (issues.isEmpty()) {
         try {
            switch (this.connection.authenticationType) {
               case USER_PASSWORD:
                  authenticationField = "conf.controlHubConfig.connection.username";
                  Map loginJson = new HashMap();
                  loginJson.put("userName", this.connection.username.get());
                  loginJson.put("password", this.connection.password.get());
                  response = this.createClientBuilder().build().target(baseUrl + "security/public-rest/v1/authentication/login").request().post(Entity.json(loginJson));
                  break;
               case API_USER_CREDENTIALS:
                  authenticationField = "conf.controlHubConfig.connection.authToken";
                  if (!((Source.Context)this.getContext()).getConfiguration().get("com.streamsets.pipeline.stage.orchestration.schApiUserCredentials.enabled", false)) {
                     issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CREDENTIALS.name(), "conf.controlHubConfig.connection.authenticationType", StartJobErrors.START_JOB_09, new Object[0]));
                  } else {
                     Map headers = ImmutableMap.of("X-SS-App-Component-Id".toLowerCase(), this.connection.componentId.get(), "X-SS-App-Auth-Token".toLowerCase(), this.connection.authToken.get(), "X-Requested-By".toLowerCase(), "orchestration-stage", "X-SS-REST-CALL".toLowerCase(), "true");
                     ClientBuilder clientBuilder = this.createClientBuilder();
                     clientBuilder.register(new ApiCredentialsInjector(headers));
                     response = clientBuilder.build().target(baseUrl + "rest/v1/server/info").request().get();
                  }
                  break;
               default:
                  issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CREDENTIALS.name(), "conf.controlHubConfig.connection.authenticationType", StartJobErrors.START_JOB_09, new Object[0]));
            }

            if (issues.isEmpty()) {
               if (response == null) {
                  issues.add(((Source.Context)this.getContext()).createConfigIssue(OrchestratorConnectionGroups.CREDENTIALS.name(), authenticationField, OrchestratorConnectionVerifierErrors.ORCHESTRATOR_CONNECTION_3, new Object[0]));
               } else if (response.getStatus() != Status.OK.getStatusCode()) {
                  issues.add(((Source.Context)this.getContext()).createConfigIssue(OrchestratorConnectionGroups.CREDENTIALS.name(), authenticationField, OrchestratorConnectionVerifierErrors.ORCHESTRATOR_CONNECTION_1, new Object[]{response.getStatus(), response.readEntity(String.class)}));
               }
            }
         } catch (StageException var8) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(OrchestratorConnectionGroups.CREDENTIALS.name(), authenticationField, OrchestratorConnectionVerifierErrors.ORCHESTRATOR_CONNECTION_2, new Object[]{var8.toString()}));
         }
      }

   }

   private ClientConfig createClientConfig() {
      ClientConfig clientConfig = (new ClientConfig()).property("jersey.config.client.connectTimeout", 10000).property("jersey.config.client.readTimeout", 10000);
      if (this.connection.useProxy) {
         clientConfig = clientConfig.connectorProvider(new GrizzlyConnectorProvider(new GrizzlyClientCustomizer(true, this.connection.proxy.username.get().isEmpty() ? null : this.connection.proxy.username.get(), this.connection.proxy.password.get().isEmpty() ? null : this.connection.proxy.password.get())));
      }

      return clientConfig;
   }

   private ClientBuilder createClientBuilder() {
      ClientConfig clientConfig = this.createClientConfig();
      ClientBuilder clientBuilder = ClientBuilder.newBuilder().withConfig(clientConfig);
      if (this.connection.tlsConfig.tlsEnabled) {
         clientBuilder.sslContext(this.connection.tlsConfig.getSslContext());
      }

      return clientBuilder;
   }
}
