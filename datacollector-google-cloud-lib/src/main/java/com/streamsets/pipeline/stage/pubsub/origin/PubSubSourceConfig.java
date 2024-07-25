package com.streamsets.pipeline.stage.pubsub.origin;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.googlecloud.PubSubCredentialsConfig;
import com.streamsets.pipeline.stage.origin.lib.BasicConfig;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;

public class PubSubSourceConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Data Format",
      description = "Format of data in the topic",
      displayPosition = 1,
      displayMode = DisplayMode.BASIC,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Subscription ID",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "PUBSUB"
   )
   public String subscriptionId;
   @ConfigDefBean(
      groups = {"PUBSUB"}
   )
   public BasicConfig basic = new BasicConfig();
   @ConfigDefBean(
      groups = {"ADVANCED"}
   )
   public PubSubAdvancedConfig advanced = new PubSubAdvancedConfig();
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataParserFormatConfig dataFormatConfig = new DataParserFormatConfig();
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1",
      label = "Num Pipeline Runners",
      description = "Maximum number of pipeline runners. Sets the parallelism of the pipeline.",
      displayPosition = 80,
      displayMode = DisplayMode.ADVANCED,
      group = "#0",
      min = 1L,
      max = 2147483647L
   )
   public int maxThreads;
   @ConfigDefBean(
      groups = {"CREDENTIALS"}
   )
   public PubSubCredentialsConfig credentials = new PubSubCredentialsConfig();
}
