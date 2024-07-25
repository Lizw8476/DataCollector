package com.streamsets.pipeline.stage.processor.fieldrenamer;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.OnStagePreConditionFailure;
import com.streamsets.pipeline.config.OnStagePreConditionFailureChooserValues;

public class FieldRenamerProcessorErrorHandler {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "TO_ERROR",
      label = "Source Field Does Not Exist",
      description = "Response when records do not include the specified source fields.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "RENAME"
   )
   @ValueChooserModel(OnStagePreConditionFailureChooserValues.class)
   public OnStagePreConditionFailure nonExistingFromFieldHandling;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "TO_ERROR",
      label = "Target Field Already Exists",
      description = "Response when records include field names that match the specified target fields.",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "RENAME"
   )
   @ValueChooserModel(ExistingFieldHandlingChooserValues.class)
   public ExistingToFieldHandling existingToFieldHandling;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "TO_ERROR",
      label = "Multiple Source Field Matches",
      description = "Response when source fields match multiple source field regular expressions.",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "RENAME"
   )
   @ValueChooserModel(OnStagePreConditionFailureChooserValues.class)
   public OnStagePreConditionFailure multipleFromFieldsMatching;

   public FieldRenamerProcessorErrorHandler() {
      this.nonExistingFromFieldHandling = OnStagePreConditionFailure.TO_ERROR;
      this.existingToFieldHandling = ExistingToFieldHandling.TO_ERROR;
      this.multipleFromFieldsMatching = OnStagePreConditionFailure.TO_ERROR;
   }
}
