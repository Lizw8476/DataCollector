package com.streamsets.pipeline.stage.origin.mongodb.atlas;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DSource;
import com.streamsets.pipeline.lib.event.NoMoreDataEvent;
import com.streamsets.pipeline.lib.mongodb.atlas.config.MongoDBGroups;

@StageDef(
   version = 1,
   label = "MongoDB Atlas",
   description = "Reads records from a MongoDB Atlas collection",
   icon = "mongodb-atlas.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   producesEvents = true,
   eventDefs = {NoMoreDataEvent.class},
   onlineHelpRefUrl = "",
   upgraderDef = "upgrader/MongoDBAtlasDSource.yaml",
   resetOffset = true,
   tags = {"Mongo", "MongoDB", "Atlas"}
)
@ConfigGroups(MongoDBGroups.class)
@GenerateResourceBundle
@HideConfigs({"configBean.writeConcern"})
public class MongoDBAtlasDSource extends DSource {
   @ConfigDefBean
   public MongoDBAtlasSourceConfigBean configBean;

   protected Source createSource() {
      return new MongoDBAtlasSource(this.configBean);
   }
}
