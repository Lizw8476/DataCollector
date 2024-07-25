package com.streamsets.pipeline.lib.generator.avro;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class AvroDefaultConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Avro Type",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   @ValueChooserModel(AvroTypeValueChooser.class)
   public AvroType avroType;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Default Value",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   public String defaultValue;

   public AvroDefaultConfig() {
   }

   public AvroDefaultConfig(AvroType type, String defaultValue) {
      this.avroType = type;
      this.defaultValue = defaultValue;
   }
}
