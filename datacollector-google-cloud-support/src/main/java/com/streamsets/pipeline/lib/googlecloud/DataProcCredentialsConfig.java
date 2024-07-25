package com.streamsets.pipeline.lib.googlecloud;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.stage.common.CredentialsProviderChooserValues;
import com.streamsets.pipeline.stage.common.CredentialsProviderType;

public class DataProcCredentialsConfig extends GoogleCloudCredentialsConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Project ID",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public String projectId = "";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Credentials Provider",
      defaultValue = "DEFAULT_PROVIDER",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   @ValueChooserModel(CredentialsProviderChooserValues.class)
   public CredentialsProviderType credentialsProvider;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Credentials File Path (JSON)",
      description = "Path to the credentials file.",
      dependsOn = "credentialsProvider",
      triggeredByValue = {"JSON_PROVIDER"},
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public String path = "";
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      mode = Mode.JSON,
      label = "Credentials File Content (JSON)",
      description = "Content of the credentials file",
      dependsOn = "credentialsProvider",
      triggeredByValue = {"JSON"},
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public CredentialValue credentialsFileContent;

   public CredentialsProviderType getCredentialsProvider() {
      return this.credentialsProvider;
   }

   public String getPath() {
      return this.path;
   }

   public String getProjectId() {
      return this.projectId;
   }

   public CredentialValue getCredentialsFileContent() {
      return this.credentialsFileContent;
   }
}
