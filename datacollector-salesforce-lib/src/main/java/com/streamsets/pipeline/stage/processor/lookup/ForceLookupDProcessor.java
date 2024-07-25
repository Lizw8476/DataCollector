package com.streamsets.pipeline.stage.processor.lookup;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import com.streamsets.pipeline.lib.salesforce.ForceLookupConfigBean;

@StageDef(
   version = 7,
   label = "Salesforce Lookup",
   description = "Lookup records in Salesforce to enrich records",
   icon = "salesforce.png",
   upgrader = ForceLookupProcessorUpgrader.class,
   upgraderDef = "upgrader/ForceLookupDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_fhn_yrk_yx"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
@HideConfigs({"forceConfig.useCompression", "forceConfig.showTrace", "forceConfig.cacheConfig.retryOnCacheMiss", "forceConfig.queryExistingData"})
public class ForceLookupDProcessor extends DProcessor {
   @ConfigDefBean
   public ForceLookupConfigBean forceConfig;

   protected Processor createProcessor() {
      return new ForceLookupProcessor(this.forceConfig);
   }
}
