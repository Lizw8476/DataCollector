package com.streamsets.pipeline.stage.processor.fieldorder;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageBehaviorFlags;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import com.streamsets.pipeline.stage.processor.fieldorder.config.Groups;
import com.streamsets.pipeline.stage.processor.fieldorder.config.OrderConfigBean;

@StageDef(
   version = 1,
   label = "Field Order",
   description = "Order MAP or LIST_MAP fields into LIST_MAP or LIST.",
   icon = "order.png",
   flags = {StageBehaviorFlags.PURE_FUNCTION},
   upgraderDef = "upgrader/FieldOrderDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_myf_wfv_vy"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class FieldOrderDProcessor extends DProcessor {
   @ConfigDefBean
   public OrderConfigBean config;

   protected Processor createProcessor() {
      return new FieldOrderProcessor(this.config);
   }
}
