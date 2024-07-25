package com.streamsets.pipeline.stage.processor.fieldvaluereplacer;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.util.List;

public class FieldValueConditionalReplacerConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Fields to Replace",
      description = "Specify names of fields ",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC
   )
   @FieldSelectorModel
   public List fieldNames;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "LESS_THAN",
      label = "Operator",
      description = "Select comparison operator < = > ",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   @ValueChooserModel(OperatorChooser.class)
   public String operator;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Comparison Value",
      description = "Literal value to compare against",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC
   )
   public String comparisonValue;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Replacement Value",
      description = "Replacement Value",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC
   )
   public String replacementValue;
}
