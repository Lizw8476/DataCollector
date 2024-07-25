package com.streamsets.pipeline.stage.processor.kv.local;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.processor.kv.LookupMode;
import com.streamsets.pipeline.stage.processor.kv.LookupModeChooserValues;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LocalLookupConfig {
   @ConfigDef(
      required = false,
      type = Type.MAP,
      label = "Values",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "LOCAL"
   )
   public Map values = new HashMap();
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
   public List lookups = new ArrayList();

   public LocalStore createStore() {
      return new LocalStore(this);
   }
}
