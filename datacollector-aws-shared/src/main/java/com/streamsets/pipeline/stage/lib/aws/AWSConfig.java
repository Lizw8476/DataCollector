package com.streamsets.pipeline.stage.lib.aws;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.api.credential.CredentialValue;

@LimitedPrivate
@Unstable
public class AWSConfig {
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.MODEL,
      label = "Authentication Method",
      defaultValue = "WITH_CREDENTIALS",
      displayPosition = -190,
      group = "#0"
   )
   @ValueChooserModel(AWSCredentialModeChooserValues.class)
   public AWSCredentialMode credentialMode;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.CREDENTIAL,
      label = "Access Key ID",
      displayPosition = -180,
      group = "#0",
      dependsOn = "credentialMode",
      triggeredByValue = {"WITH_CREDENTIALS"}
   )
   public CredentialValue awsAccessKeyId;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.CREDENTIAL,
      label = "Secret Access Key",
      displayPosition = -170,
      group = "#0",
      dependsOn = "credentialMode",
      triggeredByValue = {"WITH_CREDENTIALS"}
   )
   public CredentialValue awsSecretAccessKey;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.BOOLEAN,
      label = "Assume Role",
      description = "Temporarily assume a specified role to connect to Amazon",
      defaultValue = "false",
      displayPosition = -160,
      group = "#0",
      dependsOn = "credentialMode",
      triggeredByValue = {"WITH_IAM_ROLES", "WITH_CREDENTIALS"}
   )
   public boolean isAssumeRole;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.STRING,
      label = "Role Session Name",
      description = "Optional name for the session created by assuming a role. Overrides the default unique identifier.",
      displayPosition = -150,
      group = "#0",
      dependsOn = "isAssumeRole",
      triggeredByValue = {"true"}
   )
   public String roleSessionName;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.CREDENTIAL,
      label = "Role ARN",
      description = "Amazon resource name of the role to assume",
      defaultValue = "arn:aws:iam::<account-id>:role/role-name",
      displayPosition = -140,
      group = "#0",
      dependsOn = "isAssumeRole",
      triggeredByValue = {"true"}
   )
   public CredentialValue roleARN;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.NUMBER,
      label = "Session Timeout (secs)",
      description = "Maximum time for each session. Use a value in the following range: 3600 - 43200. The session is refreshed if the pipeline continues to run.",
      displayPosition = -130,
      defaultValue = "3600",
      min = 3600L,
      max = 43200L,
      group = "#0",
      dependsOn = "isAssumeRole",
      triggeredByValue = {"true"}
   )
   public int sessionDuration;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      label = "Set Session Tags",
      description = "Specify session tags in the IAM policy to require that the currently logged in user who starts the pipeline has access to assume the specified role",
      defaultValue = "true",
      displayPosition = -120,
      group = "#0",
      dependsOn = "isAssumeRole",
      triggeredByValue = {"true"}
   )
   public boolean setSessionTags;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      label = "External ID",
      description = "Optional information that you can use in an IAM role trust policy to designate who can assume the role",
      displayPosition = -110,
      group = "#0",
      dependsOn = "isAssumeRole",
      triggeredByValue = {"true"}
   )
   public String externalID;
   public boolean disableChunkedEncoding;

   public AWSConfig() {
      this.credentialMode = AWSCredentialMode.WITH_CREDENTIALS;
      this.roleSessionName = "";
      this.disableChunkedEncoding = false;
   }
}
