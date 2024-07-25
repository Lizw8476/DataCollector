package com.streamsets.pipeline.stage.util.http;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;

public class SecurePropertyConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Name",
      group = "HTTP",
      displayMode = DisplayMode.BASIC
   )
   public String key;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Value",
      group = "HTTP",
      displayMode = DisplayMode.BASIC
   )
   public CredentialValue value;
}
