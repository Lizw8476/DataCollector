package com.streamsets.pipeline.stage.destination.syslog;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;
import com.streamsets.pipeline.api.service.ServiceConfiguration;
import com.streamsets.pipeline.api.service.ServiceDependency;
import com.streamsets.pipeline.api.service.dataformats.DataFormatGeneratorService;

@StageDef(
   version = 2,
   label = "Syslog",
   description = "Writes data to syslog",
   icon = "syslog.png",
   recordsByRef = true,
   onlineHelpRefUrl = "index.html?contextID=task_bbc_pt5_w2b",
   upgrader = SyslogTargetUpgrader.class,
   upgraderDef = "upgrader/SyslogDTarget.yaml",
   services = {@ServiceDependency(
   service = DataFormatGeneratorService.class,
   configuration = {@ServiceConfiguration(
   name = "displayFormats",
   value = "AVRO,BINARY,DELIMITED,JSON,PROTOBUF,SDC_JSON,TEXT,XML"
)}
)}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class SyslogDTarget extends DTarget {
   @ConfigDefBean
   public SyslogTargetConfig config;

   protected Target createTarget() {
      return new SyslogTarget(this.config);
   }
}
