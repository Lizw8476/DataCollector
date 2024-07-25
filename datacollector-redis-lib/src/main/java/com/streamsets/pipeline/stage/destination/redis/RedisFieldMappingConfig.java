package com.streamsets.pipeline.stage.destination.redis;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.redis.DataType;
import com.streamsets.pipeline.lib.redis.DataTypeChooserValues;

public class RedisFieldMappingConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "/",
      label = "Key",
      description = "Field to use for the key",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String keyExpr;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "/",
      label = "Value",
      description = "Field to use for the value",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String valExpr;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "STRING",
      label = "Data Type",
      description = "The data type for the value",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC
   )
   @ValueChooserModel(DataTypeChooserValues.class)
   public DataType dataType;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "",
      label = "TTL (sec)",
      description = "Set a timeout on key (sec)",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC
   )
   public int ttl;

   public RedisFieldMappingConfig() {
      this.dataType = DataType.STRING;
      this.ttl = -1;
   }
}
