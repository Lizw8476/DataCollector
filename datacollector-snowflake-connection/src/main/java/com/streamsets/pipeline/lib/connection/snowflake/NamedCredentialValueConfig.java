package com.streamsets.pipeline.lib.connection.snowflake;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;

public class NamedCredentialValueConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Key",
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
