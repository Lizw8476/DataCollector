package com.streamsets.pipeline.stage.cloudstorage.lib.connection;

import com.google.cloud.storage.StorageOptions;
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
import com.streamsets.pipeline.stage.GoogleCloudStorageConnection;
import com.streamsets.pipeline.stage.cloudstorage.lib.Errors;
import com.streamsets.pipeline.stage.cloudstorage.origin.Groups;
import com.streamsets.pipeline.stage.common.CredentialsProviderType;
import com.streamsets.pipeline.stage.common.GoogleConnectionGroups;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@StageDef(
   version = 1,
   label = "Google Cloud Storage Connection Verifier",
   description = "Verifies connections for Google Cloud Storage",
   upgraderDef = "upgrader/CloudStorageConnectionVerifier.yaml",
   onlineHelpRefUrl = ""
)
@HideStage({Type.CONNECTION_VERIFIER})
@ConfigGroups(GoogleConnectionGroups.class)
@ConnectionVerifierDef(
   verifierType = "STREAMSETS_GOOGLE_CLOUD_STORAGE",
   connectionFieldName = "connection",
   connectionSelectionFieldName = "connectionSelection"
)
public class CloudStorageConnectionVerifier extends ConnectionVerifier {
   private static final Logger LOG = LoggerFactory.getLogger(CloudStorageConnectionVerifier.class);
   public static final String CONN_CREDENTIALS_PROVIDER = "connection.credentialsProvider";
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.MODEL,
      connectionType = "STREAMSETS_GOOGLE_CLOUD_STORAGE",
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
   public GoogleCloudStorageConnection connection;

   protected List initConnection() {
      List issues = new ArrayList();
      GoogleCloudCredentialsConfig credentialsConfig = new CloudStorageVerifierCredentialsConfig();
      credentialsConfig.getCredentialsProvider(this.getContext(), issues).ifPresent((provider) -> {
         if (this.init().isEmpty()) {
            try {
               if (provider.getCredentials() != null) {
                  ((StorageOptions.Builder)StorageOptions.newBuilder().setCredentials(provider.getCredentials())).build().getService();
               } else {
                  issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CREDENTIALS.name(), "connection.credentialsProvider", Errors.GCS_13, new Object[0]));
               }
            } catch (IOException var4) {
               LOG.error("Error when initializing storage. Reason : {}", var4.toString());
               issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.CREDENTIALS.name(), "connection.credentialsProvider", Errors.GCS_01, new Object[]{var4}));
            }
         }

      });
      return issues;
   }

   private class CloudStorageVerifierCredentialsConfig extends GoogleCloudCredentialsConfig {
      private CloudStorageVerifierCredentialsConfig() {
      }

      public CredentialsProviderType getCredentialsProvider() {
         return CloudStorageConnectionVerifier.this.connection.getCredentialsProvider();
      }

      public String getPath() {
         return CloudStorageConnectionVerifier.this.connection.getPath();
      }

      public String getProjectId() {
         return CloudStorageConnectionVerifier.this.connection.getProjectId();
      }

      public CredentialValue getCredentialsFileContent() {
         return CloudStorageConnectionVerifier.this.connection.credentialsFileContent;
      }

      // $FF: synthetic method
      CloudStorageVerifierCredentialsConfig(Object x1) {
         this();
      }
   }
}
