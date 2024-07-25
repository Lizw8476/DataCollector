package com.streamsets.pipeline.stage.destination.solr;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;

@GenerateResourceBundle
@StageDef(
   version = 7,
   label = "Solr",
   description = "Upload data to an Apache Solr",
   icon = "solr.png",
   onlineHelpRefUrl = "index.html?contextID=task_ld1_phr_wr",
   upgrader = SolrDTargetUpgrader.class,
   upgraderDef = "upgrader/SolrDTarget.yaml"
)
@ConfigGroups(Groups.class)
public class SolrDTarget extends DTarget {
   @ConfigDefBean
   public SolrConfigBean conf;

   protected Target createTarget() {
      return new SolrTarget(this.conf);
   }
}
