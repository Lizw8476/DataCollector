package com.streamsets.pipeline.stage.processor.fieldtypeconverter;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageBehaviorFlags;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import java.util.ArrayList;
import java.util.List;

@StageDef(
   version = 3,
   label = "Field Type Converter",
   description = "Converts the data type of a field(s)",
   icon = "converter.png",
   onlineHelpRefUrl = "index.html?contextID=task_g23_2tq_wq",
   flags = {StageBehaviorFlags.PURE_FUNCTION},
   upgrader = FieldTypeConverterProcessorUpgrader.class,
   upgraderDef = "upgrader/FieldTypeConverterDProcessor.yaml"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class FieldTypeConverterDProcessor extends DProcessor {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "BY_FIELD",
      label = "Conversion Method",
      description = "Select type of conversion that will be performed.",
      displayPosition = 5,
      displayMode = DisplayMode.BASIC,
      group = "TYPE_CONVERSION"
   )
   @ValueChooserModel(ConvertByChooserValues.class)
   public ConvertBy convertBy;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "",
      label = "",
      description = "Configures field by names that should be converted",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "TYPE_CONVERSION",
      dependsOn = "convertBy",
      triggeredByValue = {"BY_FIELD"}
   )
   @ListBeanModel
   public List fieldTypeConverterConfigs = new ArrayList();
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "",
      label = "",
      description = "Configure types that should be converted. All fields of given type in a record will be converted.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "TYPE_CONVERSION",
      dependsOn = "convertBy",
      triggeredByValue = {"BY_TYPE"}
   )
   @ListBeanModel
   public List wholeTypeConverterConfigs = new ArrayList();

   protected Processor createProcessor() {
      return new FieldTypeConverterProcessor(this.convertBy, this.fieldTypeConverterConfigs, this.wholeTypeConverterConfigs);
   }
}
