package com.streamsets.pipeline.stage.destination.influxdb;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;

@StageDef(
   version = 2,
   label = "InfluxDB",
   description = "Writes data to InfluxDB",
   icon = "influxdb.png",
   execution = {ExecutionMode.STANDALONE, ExecutionMode.CLUSTER_BATCH, ExecutionMode.CLUSTER_YARN_STREAMING, ExecutionMode.EDGE, ExecutionMode.EMR_BATCH},
   upgraderDef = "upgrader/InfluxDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_fgx_vcc_fv"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class InfluxDTarget extends DTarget {
   @ConfigDefBean(
      groups = {"INFLUX"}
   )
   public InfluxConfigBean conf;

   protected Target createTarget() {
      return new InfluxTarget(this.conf);
   }
}
