package com.streamsets.pipeline.stage.destination.redis;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.common.RedisConnectionConfigBean;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.stage.destination.lib.DataGeneratorFormatConfig;
import java.util.List;

public class RedisTargetConfig extends RedisConnectionConfigBean {
   public static final String REDIS_TARGET_CONFIG_PREFIX = "RedisTargetConfig.";
   @ConfigDef(
      type = Type.NUMBER,
      label = "Connection Timeout (sec)",
      defaultValue = "60",
      required = true,
      min = 1L,
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED,
      group = "REDIS"
   )
   public int connectionTimeout = 60;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Retry Attempts",
      defaultValue = "0",
      required = true,
      min = 0L,
      displayPosition = 21,
      displayMode = DisplayMode.ADVANCED,
      group = "REDIS"
   )
   public int maxRetries = 0;
   @ConfigDef(
      type = Type.NUMBER,
      label = "Max Batch Wait Time",
      defaultValue = "${5 * SECONDS}",
      required = true,
      elDefs = {TimeEL.class},
      evaluation = Evaluation.IMPLICIT,
      displayPosition = 22,
      displayMode = DisplayMode.ADVANCED,
      group = "REDIS"
   )
   public long maxBatchWaitTime;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Mode",
      description = "Whether to write the data in batches as key-value pairs or to publish the data as messages",
      defaultValue = "BATCH",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "REDIS"
   )
   @ValueChooserModel(ModeTypeChooserValues.class)
   public ModeType mode;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "",
      label = "Fields",
      description = "Key names, their values and storage type",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "REDIS",
      dependsOn = "mode",
      triggeredByValue = {"BATCH"}
   )
   @ListBeanModel
   public List redisFieldMapping;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Data Format",
      defaultValue = "JSON",
      displayPosition = 1,
      displayMode = DisplayMode.BASIC,
      group = "DATA_FORMAT",
      dependsOn = "mode",
      triggeredByValue = {"PUBLISH"}
   )
   @ValueChooserModel(ProducerDataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDef(
      required = false,
      type = Type.LIST,
      label = "Channel",
      description = "Channel to publish the messages to",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "REDIS",
      dependsOn = "mode",
      triggeredByValue = {"PUBLISH"}
   )
   public List channel;
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataGeneratorFormatConfig dataFormatConfig;

   public RedisTargetConfig() {
      this.mode = ModeType.BATCH;
      this.dataFormat = DataFormat.JSON;
      this.dataFormatConfig = new DataGeneratorFormatConfig();
   }
}
