package com.streamsets.pipeline.lib.salesforce.connection;

import com.sforce.soap.partner.PartnerConnection;
import com.sforce.ws.ConnectorConfig;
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
import com.streamsets.pipeline.lib.salesforce.Errors;
import com.streamsets.pipeline.stage.origin.salesforce.Groups;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@StageDef(
   version = 1,
   label = "Salesforce Connection Verifier",
   description = "Verifies connection to Salesforce",
   upgraderDef = "upgrader/SalesforceConnectionVerifierUpgrader.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(SalesforceConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_SALESFORCE",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class SalesforceConnectionVerifier extends ConnectionVerifier {
   private static final Logger LOG = LoggerFactory.getLogger(SalesforceConnection.class);
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_SALESFORCE",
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
   public SalesforceConnection connection;

   protected List initConnection() {
      List issues = new ArrayList();

      try {
         ConnectorConfig partnerConfig = new ConnectorConfig();
         if (this.connection.authType.equals(AuthType.BASIC)) {
            partnerConfig.setUsername(this.connection.username.get());
            partnerConfig.setPassword(this.connection.password.get());
            partnerConfig.setAuthEndpoint("https://" + this.connection.authEndpoint + "/services/Soap/u/" + this.connection.apiVersion);
            if (this.connection.useProxy) {
               partnerConfig.setProxy(this.connection.proxyHostname, this.connection.proxyPort);
               if (this.connection.useProxyCredentials) {
                  partnerConfig.setProxyUsername(this.connection.proxyUsername.get());
                  partnerConfig.setProxyPassword(this.connection.proxyPassword.get());
               }
            }
         }

         if (this.connection.authType.equals(AuthType.OAUTH)) {
            try {
               SalesforceJWTResponse sessionConfig = this.connection.getSessionConfig();
               String serviceEndpoint = sessionConfig.getInstanceUrl() + "/services/Soap/u/" + this.connection.apiVersion;
               partnerConfig.setServiceEndpoint(serviceEndpoint);
               partnerConfig.setSessionId(sessionConfig.getAccessToken());
            } catch (JWTGenerationException var5) {
               LOG.debug(Errors.FORCE_48.getMessage());
               issues.add(((Source.Context)this.getContext()).createConfigIssue("Salesforce", "connection", Errors.FORCE_48, new Object[0]));
            } catch (SessionIdFailureException var6) {
               LOG.debug(Errors.FORCE_49.getMessage());
               issues.add(((Source.Context)this.getContext()).createConfigIssue("Salesforce", "connection", Errors.FORCE_49, new Object[0]));
            } catch (Exception var7) {
               issues.add(((Source.Context)this.getContext()).createConfigIssue("Salesforce", "connection", Errors.FORCE_50, new Object[]{var7.getMessage()}));
            }
         }

         String var10000 = this.connection.apiVersion;
         Objects.requireNonNull(this.connection);
         if (!var10000.matches("\\d+\\.?\\d+\\.?\\d+")) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.FORCE.name(), "forceConfig.apiVersion", Errors.FORCE_51, new Object[0]));
         }

         if (issues.isEmpty()) {
            new PartnerConnection(partnerConfig);
            if (partnerConfig.getSessionId().isEmpty()) {
               issues.add(((Source.Context)this.getContext()).createConfigIssue("Salesforce", "connection", Errors.FORCE_47, new Object[0]));
               LOG.debug(Errors.FORCE_47.getMessage());
            } else {
               LOG.debug("Successfully authenticated as {}", this.connection.username);
            }
         }
      } catch (Exception var8) {
         LOG.debug(Errors.FORCE_47.getMessage());
         issues.add(((Source.Context)this.getContext()).createConfigIssue("Salesforce", "connection", Errors.FORCE_47, new Object[0]));
      }

      return issues;
   }
}
