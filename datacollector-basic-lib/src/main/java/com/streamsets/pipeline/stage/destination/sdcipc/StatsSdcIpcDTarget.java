package com.streamsets.pipeline.stage.destination.sdcipc;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.StatsAggregatorStage;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.HideStage.Type;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.api.credential.CredentialValue;
import java.util.Arrays;

@StageDef(
   version = 3,
   label = "Write to SDC RPC",
   description = "Writes pipeline Statistic records to another pipeline over SDC RPC",
   icon = "sdcipc.png",
   onlineHelpRefUrl = "",
   upgrader = StatsSdcIpcTargetUpgrader.class,
   upgraderDef = "upgrader/StatsSdcIpcDTarget.yaml"
)
@ConfigGroups(Groups.class)
@StatsAggregatorStage
@HideStage({Type.STATS_AGGREGATOR_STAGE})
@HideConfigs(
   preconditions = true,
   onErrorRecord = true,
   value = {"config.hostPorts", "config.appId"}
)
@GenerateResourceBundle
public class StatsSdcIpcDTarget extends DTarget {
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.STRING,
      label = "SDC RPC Connection",
      description = "System pipeline will be started on the specified host and port. Use the format <host>:<port>.",
      displayPosition = 10,
      group = "RPC"
   )
   public String hostPorts;
   @ConfigDef(
      required = true,
      type = com.streamsets.pipeline.api.ConfigDef.Type.CREDENTIAL,
      label = "SDC RPC ID",
      description = "The id to be assigned to the system pipeline.",
      displayPosition = 20,
      group = "RPC"
   )
   public CredentialValue appId;
   @ConfigDefBean
   public Configs config;

   protected Target createTarget() {
      this.config.retryDuringValidation = true;
      this.config.hostPorts = Arrays.asList(this.hostPorts);
      this.config.appId = this.appId;
      return new SdcIpcTarget(this.config);
   }
}
