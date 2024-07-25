package com.streamsets.pipeline.stage.processor.fieldreplacer.config;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.processor.fieldreplacer.NonExistingFieldHandling;
import com.streamsets.pipeline.stage.processor.fieldreplacer.NonExistingFieldHandlingChooserValues;
import java.util.List;

public class ReplacerConfigBean {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "ADD_FIELD",
      label = "Field Does Not Exist",
      description = "Action for data that does not contain the specified fields",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "ADVANCED"
   )
   @ValueChooserModel(NonExistingFieldHandlingChooserValues.class)
   public NonExistingFieldHandling nonExistingFieldHandling;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Replacement Rules",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "REPLACE"
   )
   @ListBeanModel
   public List rules;
}
