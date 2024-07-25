package com.streamsets.pipeline.stage.processor.fieldmask;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.FieldEL;
import com.streamsets.pipeline.lib.el.RecordEL;
import java.util.List;

public class FieldMaskConfig {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Fields to Mask",
      description = "Mask string fields. You can enter multiple fields for the same mask type.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, FieldEL.class},
      group = "MASKING"
   )
   @FieldSelectorModel
   public List fields;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "VARIABLE_LENGTH",
      label = "Mask Type",
      description = "",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "MASKING"
   )
   @ValueChooserModel(MaskTypeChooseValues.class)
   public MaskType maskType;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Custom Mask",
      description = "Use # to reveal field values. Other characters replace field values.",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      dependsOn = "maskType",
      triggeredByValue = {"CUSTOM"},
      group = "MASKING"
   )
   public String mask;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Regular Expression",
      description = "Regular expression that matches the data and groups them.",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      dependsOn = "maskType",
      triggeredByValue = {"REGEX"},
      defaultValue = "(.*)",
      group = "MASKING"
   )
   public String regex;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Groups To Show",
      description = "Comma separated list of group numbers that must be revealed in the data.",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      dependsOn = "maskType",
      triggeredByValue = {"REGEX"},
      defaultValue = "1",
      group = "MASKING"
   )
   public String groupsToShow;
}
