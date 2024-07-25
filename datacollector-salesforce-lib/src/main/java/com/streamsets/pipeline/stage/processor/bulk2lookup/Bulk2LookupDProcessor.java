package com.streamsets.pipeline.stage.processor.bulk2lookup;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import com.streamsets.pipeline.lib.salesforce.Bulk2LookupConfigBean;

@StageDef(
   version = 2,
   label = "Salesforce Bulk API 2.0 Lookup",
   description = "Lookup records in Salesforce via Bulk API 2.0 to enrich records",
   icon = "salesforce.png",
   upgraderDef = "upgrader/Bulk2LookupDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_kbx_mm2_xsb"
)
@ConfigGroups(Bulk2LookupProcessorGroups.class)
@GenerateResourceBundle
@HideConfigs({"forceConfig.connection.subscribeTimeout", "forceConfig.connection.handshakeTimeout", "forceConfig.useCompression", "forceConfig.showTrace", "forceConfig.cacheConfig.retryOnCacheMiss"})
public class Bulk2LookupDProcessor extends DProcessor {
   @ConfigDefBean
   public Bulk2LookupConfigBean forceConfig;

   protected Processor createProcessor() {
      return new Bulk2LookupProcessor(this.forceConfig);
   }
}
