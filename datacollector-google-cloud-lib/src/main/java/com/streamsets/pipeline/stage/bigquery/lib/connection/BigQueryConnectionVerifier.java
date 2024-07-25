package com.streamsets.pipeline.stage.bigquery.lib.connection;

import com.google.auth.Credentials;
import com.google.cloud.bigquery.BigQuery;
import com.google.common.annotations.VisibleForTesting;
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
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.googlecloud.GoogleCloudCredentialsConfig;
import com.streamsets.pipeline.stage.GoogleBigQueryConnection;
import com.streamsets.pipeline.stage.bigquery.lib.BigQueryDelegate;
import com.streamsets.pipeline.stage.bigquery.lib.Errors;
import com.streamsets.pipeline.stage.bigquery.lib.Groups;
import com.streamsets.pipeline.stage.common.CredentialsProviderType;
import com.streamsets.pipeline.stage.common.GoogleConnectionGroups;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@StageDef(
   version = 1,
   label = "Google BigQuery Connection Verifier",
   description = "Verifies connections for Google BigQuery",
   upgraderDef = "upgrader/BigQueryConnectionVerifier.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(GoogleConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_GOOGLE_BIG_QUERY",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class BigQueryConnectionVerifier extends ConnectionVerifier {
   private static final Logger LOG = LoggerFactory.getLogger(BigQueryConnectionVerifier.class);
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_GOOGLE_BIG_QUERY",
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
   public GoogleBigQueryConnection connection;

   protected List initConnection() {
      List issues = new ArrayList();
      GoogleCloudCredentialsConfig credentialsConfig = new BigQueryVerifierCredentialsConfig();
      credentialsConfig.getCredentialsProvider(this.getContext(), issues).ifPresent((provider) -> {
         if (issues.isEmpty()) {
            try {
               Optional.ofNullable(provider.getCredentials()).ifPresent((credentials) -> {
                  new BigQueryDelegate(this.getBigQuery(credentials), false);
               });
            } catch (IOException var4) {
               LOG.error(Errors.BIGQUERY_05.getMessage(), var4);
               issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CREDENTIALS.name(), "conf.credentials.connection.credentialsProvider", Errors.BIGQUERY_05, new Object[0]));
            }
         }

      });
      return issues;
   }

   @VisibleForTesting
   BigQuery getBigQuery(Credentials credentials) {
      return BigQueryDelegate.getBigquery(credentials, this.connection.getProjectId());
   }

   private class BigQueryVerifierCredentialsConfig extends GoogleCloudCredentialsConfig {
      private BigQueryVerifierCredentialsConfig() {
      }

      public CredentialsProviderType getCredentialsProvider() {
         return BigQueryConnectionVerifier.this.connection.getCredentialsProvider();
      }

      public String getPath() {
         return BigQueryConnectionVerifier.this.connection.getPath();
      }

      public String getProjectId() {
         return BigQueryConnectionVerifier.this.connection.getProjectId();
      }

      public CredentialValue getCredentialsFileContent() {
         return BigQueryConnectionVerifier.this.connection.credentialsFileContent;
      }

      // $FF: synthetic method
      BigQueryVerifierCredentialsConfig(Object x1) {
         this();
      }
   }
}
