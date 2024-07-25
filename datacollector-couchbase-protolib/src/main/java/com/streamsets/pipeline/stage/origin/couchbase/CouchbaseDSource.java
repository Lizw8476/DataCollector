package com.streamsets.pipeline.stage.origin.couchbase;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;
import com.streamsets.pipeline.lib.event.NoMoreDataEvent;

@StageDef(
   version = 1,
   label = "Couchbase",
   description = "Reads data from Couchbase",
   icon = "couchbase.png",
   execution = {ExecutionMode.STANDALONE},
   producesEvents = true,
   eventDefs = {NoMoreDataEvent.class, NoMoreBucketDataEvent.class},
   onlineHelpRefUrl = "index.html?contextID=task_wtp_kjc_fzb",
   upgraderDef = "upgrader/CouchbaseDSource.yaml"
)
@HideConfigs({"config.connection.tls.useDefaultCiperSuites", "config.connection.tls.useDefaultProtocols"})
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class CouchbaseDSource extends DPushSource {
   @ConfigDefBean
   public CouchbaseSourceConfigBean config;

   protected PushSource createPushSource() {
      return new CouchbaseSource(this.config);
   }
}
