package com.streamsets.pipeline.stage.destination.s3;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;

public class EncryptionContextBean {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Name",
      displayPosition = 10
   )
   public String key;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Value",
      displayPosition = 20
   )
   public CredentialValue value;
}
