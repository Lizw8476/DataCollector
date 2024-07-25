package com.streamsets.pipeline.stage.origin.mqtt;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;
import com.streamsets.pipeline.stage.origin.websocketserver.DataFormatChooserValues;
import java.util.List;

public class MqttClientSourceConfigBean {
   @ConfigDef(
      required = true,
      type = Type.LIST,
      label = "Topic Filter",
      description = "Specify the topics to subscribe to, which can include wildcards.",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "MQTT"
   )
   public List topicFilters;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Data Format",
      description = "MQTT payload data format",
      displayPosition = 1,
      displayMode = DisplayMode.BASIC,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataParserFormatConfig dataFormatConfig = new DataParserFormatConfig();
}
