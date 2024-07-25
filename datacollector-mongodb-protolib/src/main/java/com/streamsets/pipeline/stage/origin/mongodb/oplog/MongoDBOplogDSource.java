package com.streamsets.pipeline.stage.origin.mongodb.oplog;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.stage.origin.mongodb.MongoDBDSource;

@StageDef(
   version = 4,
   label = "MongoDB Oplog",
   description = "Reads OpLog records from MongoDB",
   icon = "mongodb.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   onlineHelpRefUrl = "index.html?contextID=task_qj5_drw_4y",
   upgrader = MongoDBOplogSourceUpgrader.class,
   upgraderDef = "upgrader/MongoDBOplogDSource.yaml",
   resetOffset = true,
   tags = {"Mongo", "MongoDB", "CDC", "OPLOG"}
)
@GenerateResourceBundle
@HideConfigs({"configBean.isCapped", "configBean.initialOffset", "configBean.offsetField", "configBean.mongoConfig.database", "configBean.offsetType"})
public class MongoDBOplogDSource extends MongoDBDSource {
   @ConfigDefBean
   public MongoDBOplogSourceConfigBean mongoDBOplogSourceConfigBean;

   protected Source createSource() {
      this.configBean.mongoConfig.database = "local";
      this.configBean.isCapped = true;
      return new MongoDBOplogSource(this.configBean, this.mongoDBOplogSourceConfigBean);
   }
}
