package com.streamsets.pipeline.stage.processor.kv.local;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;

@StageDef(
   version = 1,
   label = "Static Lookup",
   description = "Performs key-value lookups in static table.",
   icon = "dedup.png",
   upgraderDef = "upgrader/LocalLookupDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_xk1_z4r_pv"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class LocalLookupDProcessor extends DProcessor {
   @ConfigDefBean(
      groups = {"LOOKUP", "LOCAL"}
   )
   public LocalLookupConfig conf;

   protected Processor createProcessor() {
      return new LocalLookupProcessor(this.conf);
   }
}
