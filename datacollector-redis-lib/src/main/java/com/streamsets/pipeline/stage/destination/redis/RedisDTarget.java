package com.streamsets.pipeline.stage.destination.redis;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;

@StageDef(
   version = 5,
   upgrader = RedisDTargetUpgrader.class,
   upgraderDef = "upgrader/RedisDTarget.yaml",
   label = "Redis",
   description = "Writes data to Redis",
   icon = "redis.png",
   onlineHelpRefUrl = "index.html?contextID=task_mzk_lw2_gw",
   tags = {"Redis"}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class RedisDTarget extends DTarget {
   @ConfigDefBean
   public RedisTargetConfig conf;

   protected Target createTarget() {
      return new RedisTarget(this.conf);
   }
}
