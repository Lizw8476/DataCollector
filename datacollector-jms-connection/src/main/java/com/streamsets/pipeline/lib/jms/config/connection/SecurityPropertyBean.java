package com.streamsets.pipeline.lib.jms.config.connection;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;

public class SecurityPropertyBean {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Name",
      group = "CREDENTIALS",
      displayMode = DisplayMode.BASIC
   )
   public String key;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "value",
      group = "CREDENTIALS",
      displayMode = DisplayMode.BASIC
   )
   public CredentialValue value;
}
