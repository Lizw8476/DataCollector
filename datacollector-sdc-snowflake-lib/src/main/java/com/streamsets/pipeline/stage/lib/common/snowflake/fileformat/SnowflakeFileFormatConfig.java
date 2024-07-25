package com.streamsets.pipeline.stage.lib.common.snowflake.fileformat;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.stage.config.data.fileformat.FileFormatConfig;
import java.util.ArrayList;
import java.util.List;

public class SnowflakeFileFormatConfig implements FileFormatConfig {
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Trim Spaces",
      displayPosition = 100,
      group = "#0"
   )
   public boolean trimSpaces = false;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.LIST,
      defaultValue = "[]",
      label = "Values Representing Null",
      description = "Consider these values as null when loading",
      displayPosition = 110,
      group = "#0"
   )
   public List nullIf = new ArrayList();

   public boolean isTrimSpaces() {
      return this.trimSpaces;
   }

   public List getNullIf() {
      return this.nullIf;
   }
}
