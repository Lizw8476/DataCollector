package com.streamsets.pipeline.stage.processor.parser;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.common.MultipleValuesBehavior;
import com.streamsets.pipeline.stage.common.MultipleValuesBehaviorChooserValues;

public class DataParserConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Field to Parse",
      description = "String field that contains the data to parse",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "PARSER"
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String fieldPathToParse;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Target Field",
      description = "Name of the field to set the parsed data to",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "PARSER"
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String parsedFieldPath;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Multiple Values Behavior",
      description = "How to handle multiple values produced by the parser",
      defaultValue = "FIRST_ONLY",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "PARSER"
   )
   @ValueChooserModel(MultipleValuesBehaviorChooserValues.class)
   public MultipleValuesBehavior multipleValuesBehavior;

   public DataParserConfig() {
      this.multipleValuesBehavior = MultipleValuesBehavior.DEFAULT;
   }
}
