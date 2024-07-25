package com.streamsets.pipeline.stage.processor.couchbase;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DProcessor;

@StageDef(
   version = 4,
   label = "Couchbase Lookup",
   description = "Performs Couchbase lookups to enrich records",
   icon = "couchbase.png",
   upgraderDef = "upgrader/CouchbaseDProcessor.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_h5g_xxg_h3b"
)
@HideConfigs({"config.connection.tls.useDefaultCiperSuites", "config.connection.tls.useDefaultProtocols"})
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class CouchbaseDProcessor extends DProcessor {
   @ConfigDefBean
   public CouchbaseProcessorConfigBean config;

   protected Processor createProcessor() {
      return new CouchbaseProcessor(this.config);
   }
}
