package com.streamsets.pipeline.stage.destination.influxdb2;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;

@StageDef(
   version = 2,
   label = "InfluxDB 2.x",
   description = "Writes data to InfluxDB 2.x",
   icon = "influxdb2.png",
   execution = {ExecutionMode.STANDALONE},
   upgraderDef = "upgrader/Influx2DTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_wkl_rpt_tqb"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class Influx2DTarget extends DTarget {
   @ConfigDefBean(
      groups = {"INFLUX"}
   )
   public InfluxConfigBean conf;

   protected Target createTarget() {
      return new Influx2Target(this.conf);
   }
}
