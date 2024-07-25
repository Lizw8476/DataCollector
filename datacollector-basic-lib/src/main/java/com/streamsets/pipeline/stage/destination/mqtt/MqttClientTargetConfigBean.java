package com.streamsets.pipeline.stage.destination.mqtt;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.stage.destination.http.DataFormatChooserValues;
import com.streamsets.pipeline.stage.destination.lib.DataGeneratorFormatConfig;

public class MqttClientTargetConfigBean {
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Runtime Topic Resolution",
      description = "Select topic at runtime based on the field values in the record",
      displayPosition = 21,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public boolean runtimeTopicResolution;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "${record:value('/topic')}",
      label = "Topic Expression",
      description = "An expression that resolves to the name of the topic to use",
      displayPosition = 22,
      displayMode = DisplayMode.BASIC,
      elDefs = {RecordEL.class},
      group = "MQTT",
      evaluation = Evaluation.EXPLICIT,
      dependsOn = "runtimeTopicResolution",
      triggeredByValue = {"true"}
   )
   public String topicExpression;
   @ConfigDef(
      required = true,
      type = Type.TEXT,
      lines = 5,
      defaultValue = "*",
      label = "Topic White List",
      description = "A comma-separated list of valid topic names. Records with invalid topic names are treated as error records. '*' indicates that all topic names are allowed.",
      displayPosition = 23,
      displayMode = DisplayMode.BASIC,
      group = "MQTT",
      dependsOn = "runtimeTopicResolution",
      triggeredByValue = {"true"}
   )
   public String topicWhiteList;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Topic",
      defaultValue = "",
      description = "Specify the topic to deliver the message to, for example \"finance/stock/cmp\"",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "MQTT",
      dependsOn = "runtimeTopicResolution",
      triggeredByValue = {"false"}
   )
   public String topic = "";
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Retain the Message",
      description = "Whether or not the publish message should be retained by the messaging engine",
      displayPosition = 70,
      displayMode = DisplayMode.ADVANCED,
      group = "MQTT"
   )
   public boolean retained = false;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "JSON",
      label = "Data Format",
      description = "MQTT payload data format",
      displayPosition = 1,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataGeneratorFormatConfig dataGeneratorFormatConfig;

   public MqttClientTargetConfigBean() {
      this.dataFormat = DataFormat.JSON;
   }
}
