package com.streamsets.stage.config.data.fileformat;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import org.apache.commons.lang3.StringUtils;

public class StringSerializableFileFormatConfig implements FileFormatConfig {
   private static final String WHITESPACE = " ";
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      defaultValue = "\\N",
      label = "Null Value",
      description = "Characters to use to represent null values",
      displayPosition = 10,
      group = "#0"
   )
   public String nullValue;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Replace Newlines",
      description = "Replaces newline characters in string fields with the specified replacement character",
      displayPosition = 20,
      group = "#0"
   )
   public boolean replaceNewLines;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.STRING,
      defaultValue = "|",
      label = "New Line Replacement Character",
      description = "Character to use to replace newline characters",
      displayPosition = 30,
      group = "#0",
      dependencies = {@Dependency(
   configName = "replaceNewLines",
   triggeredByValues = {"true"}
)}
   )
   public String newLineReplacement;

   public String getNewLineReplacement() {
      return StringUtils.isBlank(this.newLineReplacement) ? " " : this.newLineReplacement;
   }

   public String getNullValue() {
      return this.nullValue;
   }

   public boolean isReplaceNewLines() {
      return this.replaceNewLines;
   }
}
