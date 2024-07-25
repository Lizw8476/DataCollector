package com.streamsets.pipeline.stage.origin.redis;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.common.RedisConnectionConfigBean;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;
import java.util.List;

public class RedisOriginConfigBean extends RedisConnectionConfigBean {
   public static final String DATA_FROMAT_CONFIG_BEAN_PREFIX = "dataFormatConfig.";
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Connection Timeout (sec)",
      description = "Connection timeout (sec)",
      defaultValue = "60",
      min = 1L,
      group = "REDIS",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED
   )
   public int connectionTimeout;
   @ConfigDef(
      required = false,
      type = Type.LIST,
      label = "Channels",
      description = "Channels to subscribe to",
      group = "REDIS",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC
   )
   public List subscriptionChannels;
   @ConfigDef(
      required = false,
      type = Type.LIST,
      label = "Pattern",
      description = "Subscribes to channels with names that match the pattern",
      group = "REDIS",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC
   )
   public List subscriptionPatterns;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Data Format",
      description = "Format of data",
      displayPosition = 1,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataParserFormatConfig dataFormatConfig = new DataParserFormatConfig();
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Batch Wait Time (ms)",
      defaultValue = "2000",
      description = "Maximum time to wait for data before sending a partial or empty batch",
      group = "REDIS",
      min = 1L,
      max = 2147483647L,
      displayPosition = 1000,
      displayMode = DisplayMode.ADVANCED
   )
   public int maxWaitTime = 2000;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Max Batch Size (records)",
      description = "Max number of records per batch",
      group = "REDIS",
      min = 1L,
      max = 2147483647L,
      displayPosition = 1001,
      displayMode = DisplayMode.ADVANCED
   )
   public int maxBatchSize = 1000;
}
