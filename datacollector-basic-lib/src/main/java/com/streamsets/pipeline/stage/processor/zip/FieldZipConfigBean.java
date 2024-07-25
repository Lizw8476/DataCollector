package com.streamsets.pipeline.stage.processor.zip;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.OnStagePreConditionFailure;
import com.streamsets.pipeline.config.OnStagePreConditionFailureChooserValues;
import java.util.List;

public class FieldZipConfigBean {
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Fields to Zip",
      description = "Zips the specified fields into a single list.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "ZIP"
   )
   @ListBeanModel
   public List fieldZipConfigs;
   @ConfigDef(
      required = true,
      group = "ZIP",
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Zip Values Only",
      description = "If checked, the output will be a list of two-element lists. If unchecked, the output will be a list of maps with each field value identified by the originating field name.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   public boolean valuesOnly;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "TO_ERROR",
      label = "Field Does Not Exist",
      description = "Action for data that does not contain the specified fields",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "ZIP"
   )
   @ValueChooserModel(OnStagePreConditionFailureChooserValues.class)
   public OnStagePreConditionFailure onStagePreConditionFailure;
}
