package com.streamsets.pipeline.stage.common.redshift;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.api.credential.CredentialValue;
import java.util.List;

@LimitedPrivate
@Unstable
@ConnectionDef(
   label = "Amazon Redshift",
   type = "STREAMSETS_AWS_REDSHIFT",
   description = "Connects to Amazon Redshift",
   version = 1,
   upgraderDef = "upgrader/AwsRedshiftConnection.yaml",
   supportedEngines = {ConnectionEngine.TRANSFORMER}
)
@ConfigGroups(AwsRedshiftConnectionGroups.class)
public class AwsRedshiftConnection {
   public static final String TYPE = "STREAMSETS_AWS_REDSHIFT";
   @ConfigDefBean(
      groups = {"CREDENTIALS"}
   )
   public RedshiftAWSConfig awsConfig = new RedshiftAWSConfig();
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "DB User",
      displayPosition = 20,
      group = "CREDENTIALS"
   )
   public CredentialValue dbUser = () -> {
      return "";
   };
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "DB Password",
      displayPosition = 30,
      group = "CREDENTIALS",
      dependsOn = "awsConfig.credentialMode",
      triggeredByValue = {"WITH_IAM_ROLES"}
   )
   public CredentialValue dbPass = () -> {
      return "";
   };
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "IAM Role for Unload to S3",
      description = "The Redshift DB must have this IAM role and this role must also have authorization to read from the S3 bucket",
      displayPosition = 40,
      group = "CREDENTIALS",
      dependsOn = "awsConfig.credentialMode",
      triggeredByValue = {"WITH_IAM_ROLES"}
   )
   public String iamRole;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Auto-create DB User",
      displayPosition = 30,
      group = "CREDENTIALS",
      dependsOn = "awsConfig.credentialMode",
      triggeredByValue = {"WITH_CREDENTIALS"}
   )
   public boolean autoCreateUser = false;
   @ConfigDef(
      required = false,
      type = Type.LIST,
      label = "DB Groups",
      displayPosition = 40,
      group = "CREDENTIALS",
      dependsOn = "awsConfig.credentialMode",
      triggeredByValue = {"WITH_CREDENTIALS"}
   )
   public List dbGroups;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Redshift Endpoint",
      displayPosition = 10,
      group = "REDSHIFT"
   )
   public String endpoint;
}
