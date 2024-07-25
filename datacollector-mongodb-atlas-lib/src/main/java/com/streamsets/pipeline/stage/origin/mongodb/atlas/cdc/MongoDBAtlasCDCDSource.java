package com.streamsets.pipeline.stage.origin.mongodb.atlas.cdc;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DSource;
import com.streamsets.pipeline.lib.mongodb.atlas.config.MongoDBGroups;

@StageDef(
   version = 1,
   label = "MongoDB Atlas CDC",
   description = "Reads change records from MongoDB",
   icon = "mongodb-atlas.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   onlineHelpRefUrl = "index.html?contextID=task_isb_l2b_jzb",
   upgraderDef = "upgrader/MongoDBAtlasCDCDSource.yaml",
   resetOffset = true,
   tags = {"Mongo", "MongoDB", "CDC", "Atlas", "OPLOG"}
)
@ConfigGroups(MongoDBGroups.class)
@GenerateResourceBundle
@HideConfigs({"configBean.writeConcern", "configBean.database", "configBean.collection", "configBean.offsetField"})
public class MongoDBAtlasCDCDSource extends DSource {
   @ConfigDefBean
   public MongoDBAtlasCDCSourceConfigBean configBean;

   protected Source createSource() {
      this.configBean.database = "local";
      this.configBean.collection = "oplog.rs";
      return new MongoDBAtlasCDCSource(this.configBean);
   }
}
