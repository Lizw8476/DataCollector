package com.streamsets.pipeline.stage.origin.mongodb;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DSource;
import com.streamsets.pipeline.lib.event.NoMoreDataEvent;
import com.streamsets.pipeline.stage.common.mongodb.Groups;

@StageDef(
   version = 5,
   label = "MongoDB",
   description = "Reads records from a MongoDB collection",
   icon = "mongodb.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   producesEvents = true,
   eventDefs = {NoMoreDataEvent.class},
   onlineHelpRefUrl = "index.html?contextID=task_mdf_2rs_ns",
   upgrader = MongoDBSourceUpgrader.class,
   upgraderDef = "upgrader/MongoDBDSource.yaml",
   resetOffset = true,
   tags = {"Mongo", "MongoDB"}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class MongoDBDSource extends DSource {
   @ConfigDefBean
   public MongoSourceConfigBean configBean;

   protected Source createSource() {
      return new MongoDBSource(this.configBean);
   }
}
