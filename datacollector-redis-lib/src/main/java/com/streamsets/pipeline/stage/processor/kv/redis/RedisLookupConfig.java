package com.streamsets.pipeline.stage.processor.kv.redis;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.common.RedisConnectionConfigBean;
import com.streamsets.pipeline.stage.processor.kv.CacheConfig;
import com.streamsets.pipeline.stage.processor.kv.LookupMode;
import com.streamsets.pipeline.stage.processor.kv.LookupModeChooserValues;
import java.util.ArrayList;
import java.util.List;

public class RedisLookupConfig extends RedisConnectionConfigBean {
   @ConfigDef(
      type = Type.NUMBER,
      label = "Connection Timeout (sec)",
      defaultValue = "60",
      required = true,
      min = 1L,
      group = "REDIS",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED
   )
   public int connectionTimeout = 60;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Mode",
      description = "Whether to perform a bulk lookup of all keys in the batch, or perform individual lookups per key.",
      defaultValue = "BATCH",
      displayPosition = 10,
      displayMode = DisplayMode.ADVANCED,
      group = "#0"
   )
   @ValueChooserModel(LookupModeChooserValues.class)
   public LookupMode mode;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Lookup Parameters",
      displayPosition = 20,
      group = "LOOKUP",
      displayMode = DisplayMode.BASIC
   )
   @ListBeanModel
   public List lookups = new ArrayList();
   @ConfigDefBean(
      groups = {"LOOKUP"}
   )
   public CacheConfig cache = new CacheConfig();
}
