package com.streamsets.pipeline.stage.destination.couchbase;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;

@StageDef(
   version = 6,
   label = "Couchbase",
   description = "Writes data to Couchbase",
   icon = "couchbase.png",
   recordsByRef = true,
   onlineHelpRefUrl = "index.html?contextID=task_cnl_dwq_h2b",
   upgrader = CouchbaseTargetUpgrader.class,
   upgraderDef = "upgrader/CouchbaseDTarget.yaml"
)
@HideConfigs({"config.dataFormatConfig.jsonMode", "config.connection.tls.useDefaultCiperSuites", "config.connection.tls.useDefaultProtocols"})
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class CouchbaseDTarget extends DTarget {
   @ConfigDefBean
   public CouchbaseTargetConfigBean config;

   protected Target createTarget() {
      return new CouchbaseTarget(this.config);
   }
}
