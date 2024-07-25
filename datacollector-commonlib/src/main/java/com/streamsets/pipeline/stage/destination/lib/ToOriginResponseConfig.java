package com.streamsets.pipeline.stage.destination.lib;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class ToOriginResponseConfig {
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Send Response to Origin",
      displayPosition = 400,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public boolean sendResponseToOrigin = false;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "SUCCESS_RECORDS",
      label = "Response Type",
      displayPosition = 410,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      dependsOn = "sendResponseToOrigin",
      triggeredByValue = {"true"}
   )
   @ValueChooserModel(ResponseTypeChooserValues.class)
   public ResponseType responseType;

   public ToOriginResponseConfig() {
      this.responseType = ResponseType.SUCCESS_RECORDS;
   }
}
