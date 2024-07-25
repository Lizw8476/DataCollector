package com.streamsets.pipeline.stage.processor.kv.redis;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.redis.DataType;
import com.streamsets.pipeline.lib.redis.DataTypeChooserValues;

public class RedisLookupParameterConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Key Expression",
      description = "An EL expression defining the key to use for a lookup.",
      elDefs = {RecordEL.class},
      evaluation = Evaluation.EXPLICIT,
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   public String keyExpr;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Output Field",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String outputFieldPath;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "STRING",
      label = "Data Type",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "#0"
   )
   @ValueChooserModel(DataTypeChooserValues.class)
   public DataType dataType;

   public RedisLookupParameterConfig() {
      this.dataType = DataType.STRING;
   }
}
