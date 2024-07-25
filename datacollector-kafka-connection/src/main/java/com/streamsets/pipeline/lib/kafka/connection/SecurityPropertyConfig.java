package com.streamsets.pipeline.lib.kafka.connection;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;

public class SecurityPropertyConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Name",
      group = "#0",
      displayMode = DisplayMode.BASIC
   )
   public String key;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Value",
      group = "#0",
      displayMode = DisplayMode.BASIC
   )
   public CredentialValue value;
}
