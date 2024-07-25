package com.streamsets.pipeline.stage.common.hive;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;

public class ConnectionPropertyBean {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Property Name",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   public String property;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Value",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   public CredentialValue value;
}
