package com.streamsets.pipeline.stage.origin.scheduler;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;

@StageDef(
   version = 2,
   label = "Cron Scheduler",
   description = "Generates a record with the current datetime based on a cron expression",
   icon = "scheduler.png",
   recordsByRef = true,
   execution = {ExecutionMode.STANDALONE},
   onlineHelpRefUrl = "index.html?contextID=task_hcz_x4r_2jb",
   upgraderDef = "upgrader/SchedulerDPushSource.yaml",
   tags = {"Scheduler", "Cron", "Time", "Start"}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class SchedulerDPushSource extends DPushSource {
   @ConfigDefBean
   public SchedulerConfig conf;

   protected PushSource createPushSource() {
      return new SchedulerPushSource(this.conf);
   }
}
