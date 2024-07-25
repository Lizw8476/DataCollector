package com.streamsets.pipeline.stage.common.redshift;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.InterfaceAudience.LimitedPrivate;
import com.streamsets.pipeline.api.InterfaceStability.Unstable;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.stage.lib.aws.AWSCredentialMode;

@LimitedPrivate
@Unstable
public class RedshiftAWSConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Security",
      defaultValue = "WITH_IAM_ROLES",
      displayPosition = -120,
      group = "CREDENTIALS"
   )
   @ValueChooserModel(RedshiftCredentialModeChooserValues.class)
   public AWSCredentialMode credentialMode;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Access Key ID",
      displayPosition = -110,
      group = "CREDENTIALS",
      dependsOn = "credentialMode",
      triggeredByValue = {"WITH_CREDENTIALS"}
   )
   public CredentialValue awsAccessKeyId;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Secret Access Key",
      displayPosition = -100,
      group = "CREDENTIALS",
      dependsOn = "credentialMode",
      triggeredByValue = {"WITH_CREDENTIALS"}
   )
   public CredentialValue awsSecretAccessKey;

   public RedshiftAWSConfig() {
      this.credentialMode = AWSCredentialMode.WITH_IAM_ROLES;
   }
}
