package com.streamsets.pipeline.stage.origin.s3;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;

public class S3SSEConfigBean {
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use Customer-Provided Encryption Keys",
      description = "Whether or not server-side encryption is enabled with customer-provided keys",
      defaultValue = "false",
      displayPosition = 10,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public boolean useCustomerSSEKey;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Customer Encryption Key",
      description = "256-bit, base64-encoded encryption key for Amazon S3 to use to encrypt or decrypt your data",
      defaultValue = "",
      displayPosition = 20,
      dependsOn = "useCustomerSSEKey",
      triggeredByValue = {"true"},
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public CredentialValue customerKey;
   @ConfigDef(
      required = false,
      type = Type.CREDENTIAL,
      label = "Customer Encryption Key MD5",
      description = "Base64-encoded 128-bit MD5 digest of the encryption key according to RFC 1321",
      defaultValue = "",
      displayPosition = 30,
      dependsOn = "useCustomerSSEKey",
      triggeredByValue = {"true"},
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public CredentialValue customerKeyMd5;
}
