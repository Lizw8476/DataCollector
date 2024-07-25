package com.streamsets.pipeline.hbase.api.common.processor;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.hbase.api.common.producer.HBaseConnectionConfig;
import com.streamsets.pipeline.stage.processor.kv.CacheConfig;
import com.streamsets.pipeline.stage.processor.kv.LookupMode;
import com.streamsets.pipeline.stage.processor.kv.LookupModeChooserValues;
import java.util.ArrayList;
import java.util.List;

public class HBaseLookupConfig {
   @ConfigDefBean(
      groups = {"HBASE"}
   )
   public HBaseConnectionConfig hBaseConnectionConfig = new HBaseConnectionConfig();
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Mode",
      description = "Whether to perform a bulk lookup of all keys in the batch, or perform individual lookups per key.",
      defaultValue = "BATCH",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   @ValueChooserModel(LookupModeChooserValues.class)
   public LookupMode mode;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Lookup Parameters",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "LOOKUP"
   )
   @ListBeanModel
   public List lookups;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Ignore Row Missing Field",
      description = "If set, the record will not be treated as error record when a row field path is not present in the record or if the row field value is null",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "LOOKUP"
   )
   public boolean ignoreMissingFieldPath;
   @ConfigDefBean(
      groups = {"LOOKUP"}
   )
   public CacheConfig cache;

   public HBaseLookupConfig() {
      this.mode = LookupMode.BATCH;
      this.lookups = new ArrayList();
      this.ignoreMissingFieldPath = true;
      this.cache = new CacheConfig();
   }
}
