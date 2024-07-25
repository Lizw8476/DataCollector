package com.streamsets.pipeline.lib.googlecloud;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.stage.GoogleCloudStorageConnection;
import com.streamsets.pipeline.stage.common.CredentialsProviderType;

public class CloudStorageCredentialsConfig extends GoogleCloudCredentialsConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_GOOGLE_CLOUD_STORAGE",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "#0",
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
   public GoogleCloudStorageConnection connection = new GoogleCloudStorageConnection();

   public CredentialsProviderType getCredentialsProvider() {
      return this.connection.getCredentialsProvider();
   }

   public String getPath() {
      return this.connection.getPath();
   }

   public String getProjectId() {
      return this.connection.getProjectId();
   }

   public CredentialValue getCredentialsFileContent() {
      return this.connection.getCredentialsFileContent();
   }
}
