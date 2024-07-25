package com.streamsets.pipeline.stage.webclient.common.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;

public class ExtendedDataParserFormatConfig extends DataParserFormatConfig {
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "-1",
      label = "Max Data Length (bytes)",
      description = "Larger objects are not processed, Validated before other field value of max data length",
      displayPosition = 720,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      min = -1L,
      max = 2147483647L,
      dependsOn = "dataFormat^",
      triggeredByValue = {"DELIMITED", "JSON", "LOG", "TEXT", "XML"}
   )
   public int maxDataLen;
}
