package com.streamsets.pipeline.stage.origin.cdc.maprdb;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;

@StageDef(
   version = 1,
   label = "MapR DB CDC Consumer",
   description = "Reads MapR DB CDC data from MapR Streams",
   execution = {ExecutionMode.STANDALONE},
   icon = "mapr_db.png",
   recordsByRef = true,
   upgrader = MapRDBCDCSourceUpgrader.class,
   upgraderDef = "upgrader/MapRDBCDCDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_mmx_zvm_pbb",
   tags = {"MapR", "CDC"}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class MapRDBCDCDSource extends DPushSource {
   @ConfigDefBean
   public MapRDBCDCBeanConfig conf;

   protected PushSource createPushSource() {
      return new MapRDBCDCSource(this.conf, new MapRDBCDCKafkaConsumerFactory());
   }
}
