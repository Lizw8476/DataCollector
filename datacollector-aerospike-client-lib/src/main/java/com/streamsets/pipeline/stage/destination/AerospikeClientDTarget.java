package com.streamsets.pipeline.stage.destination;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.stage.config.AerospikeClientConfigBean;
import com.streamsets.pipeline.stage.config.AerospikeClientGroups;

@StageDef(
   version = 1,
   label = "Aerospike Client",
   description = "Writes data to Aerospike",
   icon = "aerospike.png",
   upgraderDef = "upgrader/AerospikeClientTarget.yaml",
   onlineHelpRefUrl = "index.html?task_byg_sph_jxb"
)
@ConfigGroups(AerospikeClientGroups.class)
@GenerateResourceBundle
public class AerospikeClientDTarget extends DTarget {
   @ConfigDefBean
   public AerospikeClientConfigBean aerospikeClientConfigBean;

   protected Target createTarget() {
      return new AerospikeClientTarget(this.aerospikeClientConfigBean);
   }
}
