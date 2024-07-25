package com.streamsets.pipeline.stage.processor.kudulookup;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;

@StageDef(
   version = 5,
   label = "Kudu Lookup",
   description = "Performs KV lookups to enrich records",
   icon = "kudu.png",
   privateClassLoader = true,
   upgrader = KuduProcessorUpgrader.class,
   upgraderDef = "upgrader/KuduLookupDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_b5b_dyl_p1b"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class KuduLookupDProcessor extends DProcessor {
   @ConfigDefBean(
      groups = {"LOOKUP", "KUDU"}
   )
   public KuduLookupConfig conf;

   protected Processor createProcessor() {
      return new KuduLookupProcessor(this.conf);
   }
}
