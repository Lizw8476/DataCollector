package com.streamsets.pipeline.stage.origin.jdbc.cdc.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import java.util.ArrayList;
import java.util.List;

public class OracleCDCOriginConnectionPropertyConfigurationBean {
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.STRING,
      label = "Key",
      description = "Key of the property.",
      displayPosition = 10,
      group = "CONNECTION",
      defaultValue = ""
   )
   public String key;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.CREDENTIAL,
      label = "Value",
      description = "Value of the property.",
      displayPosition = 20,
      group = "CONNECTION",
      defaultValue = ""
   )
   public CredentialValue value;

   public List init(Stage.Context context) {
      return new ArrayList();
   }
}
