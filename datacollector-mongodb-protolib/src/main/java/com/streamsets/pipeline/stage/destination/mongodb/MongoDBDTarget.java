package com.streamsets.pipeline.stage.destination.mongodb;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.stage.common.mongodb.Groups;

@StageDef(
   version = 7,
   label = "MongoDB",
   description = "Writes data to MongoDB",
   icon = "mongodb.png",
   onlineHelpRefUrl = "index.html?contextID=task_mrc_k5n_4v",
   upgrader = MongoDBTargetUpgrader.class,
   upgraderDef = "upgrader/MongoDBDTarget.yaml"
)
@ConfigGroups(Groups.class)
@HideConfigs({"configBean.mongoConfig.isSingleMode"})
@GenerateResourceBundle
public class MongoDBDTarget extends DTarget {
   @ConfigDefBean
   public MongoTargetConfigBean configBean;

   protected Target createTarget() {
      return new MongoDBTarget(this.configBean);
   }
}
