package com.streamsets.transformer.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.aws.SseOption;

public class AmazonEMRConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Enable Server-Side Encryption",
      description = "Server-Side Encryption",
      defaultValue = "NONE",
      displayPosition = 50100,
      displayMode = DisplayMode.ADVANCED,
      group = "CLUSTER",
      dependsOn = "^clusterConfig.clusterType",
      triggeredByValue = {"EMR"}
   )
   @ValueChooserModel(SseOptionChooserValues.class)
   public SseOption encryption;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "AWS KMS Key ARN",
      description = "AWS KMS master encryption key that was used for the object. The KMS key you specify in the policy must use the \"arn:aws:kms:region:acct-id:key/key-id\" format.",
      displayPosition = 50200,
      dependsOn = "encryption",
      triggeredByValue = {"KMS"},
      displayMode = DisplayMode.ADVANCED,
      group = "CLUSTER"
   )
   public CredentialValue kmsKeyId;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Execution Role",
      description = "Role used for this EMR job. The EC2 instance role of the cluster must be able to assume this role.",
      defaultValue = "",
      displayPosition = 50300,
      displayMode = DisplayMode.ADVANCED,
      group = "CLUSTER",
      dependsOn = "^clusterConfig.clusterType",
      triggeredByValue = {"EMR"}
   )
   public String executionRole;
}
