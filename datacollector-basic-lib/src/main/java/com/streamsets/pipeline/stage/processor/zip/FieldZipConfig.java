package com.streamsets.pipeline.stage.processor.zip;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class FieldZipConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "First Field",
      description = "First field to zip.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String firstField;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Second Field",
      description = "Second field to zip.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String secondField;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "/zipped",
      label = "Path for Zipped Field",
      description = "Field path for the new zipped field. This field will be created by the processor.",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC
   )
   public String zippedFieldPath;
}
