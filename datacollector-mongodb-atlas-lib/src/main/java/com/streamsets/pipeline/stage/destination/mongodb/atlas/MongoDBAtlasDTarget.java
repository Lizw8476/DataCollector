package com.streamsets.pipeline.stage.destination.mongodb.atlas;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.lib.mongodb.atlas.config.MongoDBGroups;

@StageDef(
   version = 1,
   label = "MongoDB Atlas",
   description = "Writes data to MongoDB Atlas",
   icon = "mongodb-atlas.png",
   onlineHelpRefUrl = "index.html?contextID=task_ddx_jrl_sqb",
   upgraderDef = "upgrader/MongoDBAtlasDTarget.yaml"
)
@ConfigGroups(MongoDBGroups.class)
@HideConfigs({"configBean.readPreference"})
@GenerateResourceBundle
public class MongoDBAtlasDTarget extends DTarget {
   @ConfigDefBean
   public MongoDBAtlasTargetConfigBean configBean;

   protected Target createTarget() {
      return new MongoDBAtlasTarget(this.configBean);
   }
}
