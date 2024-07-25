package com.streamsets.pipeline.stage.destination.rabbitmq;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.rabbitmq.config.BaseRabbitConfigBean;
import com.streamsets.pipeline.stage.destination.lib.DataGeneratorFormatConfig;

public class RabbitTargetConfigBean extends BaseRabbitConfigBean {
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "One Message per Batch",
      description = "Generates a single Rabbit MQ message with all records in the batch",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   public boolean singleMessagePerBatch = false;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Mandatory",
      description = "Publish Rabbit MQ message with mandatory flag set",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public boolean mandatory = false;
   @ConfigDefBean(
      groups = {"RABBITMQ"}
   )
   public BasicPropertiesConfig basicPropertiesConfig = new BasicPropertiesConfig();
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Data Format",
      displayPosition = 1,
      displayMode = DisplayMode.BASIC,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(ProducerDataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataGeneratorFormatConfig dataFormatConfig;

   public RabbitTargetConfigBean() {
      this.dataFormat = DataFormat.JSON;
      this.dataFormatConfig = new DataGeneratorFormatConfig();
   }
}
