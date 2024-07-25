package com.streamsets.pipeline.lib.microservice;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.stage.destination.lib.DataGeneratorFormatConfig;

public class ResponseConfigBean {
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Send Raw Response",
      description = "Send raw response back to the originating client without an envelope",
      displayPosition = 210,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public boolean sendRawResponse;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Data Format",
      defaultValue = "JSON",
      description = "HTTP payload data format",
      displayPosition = 220,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   @ValueChooserModel(ResponseDataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDefBean(
      groups = {"#0"}
   )
   public DataGeneratorFormatConfig dataGeneratorFormatConfig;

   public ResponseConfigBean() {
      this.dataFormat = DataFormat.JSON;
      this.dataGeneratorFormatConfig = new DataGeneratorFormatConfig();
   }
}
