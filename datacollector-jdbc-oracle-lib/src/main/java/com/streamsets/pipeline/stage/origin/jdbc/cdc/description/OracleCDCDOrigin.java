package com.streamsets.pipeline.stage.origin.jdbc.cdc.description;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.definition.OracleCDCOrigin;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.definition.OracleCDCOriginGroup;
import java.util.ArrayList;
import java.util.List;

@StageDef(
   version = 5,
   label = "Oracle CDC",
   description = "Origin that processes change data capture data from Oracle LogMiner",
   icon = "oracle_cdc.png",
   onlineHelpRefUrl = "index.html?contextID=task_fnq_34k_bvb",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   resetOffset = true,
   producesEvents = true,
   eventDefs = {},
   upgraderDef = "com/streamsets/pipeline/stage/origin/jdbc/cdc/definition/upgrader/OracleCDCDOrigin.yaml",
   tags = {"Oracle", "CDC"}
)
@GenerateResourceBundle
@ConfigGroups(OracleCDCOriginGroup.class)
public class OracleCDCDOrigin extends DPushSource {
   @ConfigDefBean
   public OracleCDCOriginConfigurationBean configuration;

   protected PushSource createPushSource() {
      return new OracleCDCOrigin(this.getConfiguration());
   }

   public List init(Stage.Context context) {
      return new ArrayList();
   }

   public OracleCDCOriginConfigurationBean getConfiguration() {
      return this.configuration;
   }
}
