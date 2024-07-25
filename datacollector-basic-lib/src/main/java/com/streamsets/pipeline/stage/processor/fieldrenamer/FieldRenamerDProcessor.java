package com.streamsets.pipeline.stage.processor.fieldrenamer;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageBehaviorFlags;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import java.util.List;

@StageDef(
   version = 2,
   label = "Field Renamer",
   description = "Rename fields",
   icon = "edit.png",
   upgrader = FieldRenamerProcessorUpgrader.class,
   upgraderDef = "upgrader/FieldRenamerDProcessor.yaml",
   flags = {StageBehaviorFlags.PURE_FUNCTION},
   onlineHelpRefUrl = "index.html?contextID=task_y5g_4hh_ht"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class FieldRenamerDProcessor extends DProcessor {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "",
      label = "Fields to Rename",
      description = "Fields to rename, and target field names.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "RENAME"
   )
   @ListBeanModel
   public List renameMapping;
   @ConfigDefBean
   public FieldRenamerProcessorErrorHandler errorHandler = new FieldRenamerProcessorErrorHandler();

   protected Processor createProcessor() {
      return new FieldRenamerProcessor(this.renameMapping, this.errorHandler);
   }
}
