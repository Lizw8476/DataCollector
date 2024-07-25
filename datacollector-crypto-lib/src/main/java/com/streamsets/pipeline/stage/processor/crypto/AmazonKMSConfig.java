package com.streamsets.pipeline.stage.processor.crypto;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;

public class AmazonKMSConfig {
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Access Key ID",
      dependencies = {@Dependency(
   configName = "masterKeyProvider^",
   triggeredByValues = {"AWS_KMS"}
)},
      displayPosition = 50,
      group = "#0"
   )
   public CredentialValue accessKeyId;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Secret Access Key",
      dependencies = {@Dependency(
   configName = "masterKeyProvider^",
   triggeredByValues = {"AWS_KMS"}
)},
      displayPosition = 51,
      group = "#0"
   )
   public CredentialValue secretAccessKey;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "KMS Key ARN",
      description = "ARN for encryption key. If in the same region as default, a bare key ID may be used.",
      dependencies = {@Dependency(
   configName = "masterKeyProvider^",
   triggeredByValues = {"AWS_KMS"}
)},
      displayPosition = 60,
      group = "#0"
   )
   public String keyArn;
}
