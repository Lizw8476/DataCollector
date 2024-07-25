package com.streamsets.pipeline.stage.processor.hbase;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;
import com.streamsets.pipeline.hbase.api.common.processor.Groups;
import com.streamsets.pipeline.hbase.api.common.processor.HBaseLookupConfig;

@StageDef(
   version = 3,
   label = "HBase Lookup",
   description = "Performs KV lookups to enrich records",
   icon = "hbase.png",
   privateClassLoader = true,
   upgrader = HBaseProcessorUpgrader.class,
   upgraderDef = "upgrader/HBaseLookupDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_z25_b3q_bw"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
@HideConfigs({"conf.cache.retryOnCacheMiss"})
public class HBaseLookupDProcessor extends DProcessor {
   @ConfigDefBean(
      groups = {"LOOKUP", "HBASE"}
   )
   public HBaseLookupConfig conf;

   protected Processor createProcessor() {
      return new HBaseLookupProcessor(this.conf);
   }
}
