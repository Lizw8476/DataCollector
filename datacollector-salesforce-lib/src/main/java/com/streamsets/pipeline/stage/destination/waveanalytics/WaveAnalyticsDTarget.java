package com.streamsets.pipeline.stage.destination.waveanalytics;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.lib.waveanalytics.WaveAnalyticsConfigBean;

@StageDef(
   version = 7,
   label = "Tableau CRM",
   description = "Writes data to Salesforce Tableau CRM",
   icon = "tableau.png",
   recordsByRef = true,
   upgrader = WaveAnalyticsUpgrader.class,
   upgraderDef = "upgrader/WaveAnalyticsDTarget.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_mdt_dv3_rx"
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
@HideConfigs({"conf.useCompression", "conf.showTrace"})
public class WaveAnalyticsDTarget extends DTarget {
   public static final String WAVE_ANALYTICS_DESTINATION_CONFIG_BEAN_PREFIX = "conf";
   @ConfigDefBean
   public WaveAnalyticsConfigBean conf;

   protected Target createTarget() {
      return new WaveAnalyticsTarget(this.conf);
   }
}
