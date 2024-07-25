package com.streamsets.stage.config.data.fileformat;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;

public class JsonFileFormatConfig implements FileFormatConfig {
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Strip Outer Array",
      description = "Remove the outer JSON array before loading data",
      displayPosition = 50,
      group = "#0"
   )
   public boolean stripOuterArray = false;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Strip Null Values",
      description = "Remove null values before loading",
      displayPosition = 60,
      group = "#0"
   )
   public boolean stripNulls = false;

   public boolean isStripOuterArray() {
      return this.stripOuterArray;
   }

   public boolean isStripNulls() {
      return this.stripNulls;
   }
}
