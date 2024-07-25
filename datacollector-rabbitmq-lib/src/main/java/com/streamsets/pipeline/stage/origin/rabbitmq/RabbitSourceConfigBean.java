package com.streamsets.pipeline.stage.origin.rabbitmq;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.rabbitmq.config.BaseRabbitConfigBean;
import com.streamsets.pipeline.stage.origin.lib.BasicConfig;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;

public class RabbitSourceConfigBean extends BaseRabbitConfigBean {
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Consumer Tag",
      defaultValue = "",
      description = "Leave blank to use an auto-generated tag.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public String consumerTag = "";
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "One Record per Message",
      description = "Generates a single Record for a Rabbit MQ message",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public boolean produceSingleRecordPerMessage = false;
   @ConfigDefBean(
      groups = {"RABBITMQ"}
   )
   public BasicConfig basicConfig = new BasicConfig();
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Data Format",
      displayPosition = 1,
      displayMode = DisplayMode.BASIC,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataParserFormatConfig dataFormatConfig;

   public RabbitSourceConfigBean() {
      this.dataFormat = DataFormat.JSON;
      this.dataFormatConfig = new DataParserFormatConfig();
   }
}
