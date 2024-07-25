package com.streamsets.pipeline.stage.origin.udp;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DSource;
import com.streamsets.pipeline.api.impl.Utils;

@StageDef(
   version = 4,
   label = "UDP Source",
   description = "Listens for UDP messages on one or more ports",
   icon = "udp.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   upgrader = UDPSourceUpgrader.class,
   upgraderDef = "upgrader/UDPDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_kgn_rcv_1s",
   tags = {"UDP"}
)
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class UDPDSource extends DSource {
   public static final String CONFIG_PREFIX = "conf.";
   @ConfigDefBean
   public UDPSourceConfigBean conf;

   protected Source createSource() {
      Utils.checkNotNull(this.conf.dataFormat, "Data format cannot be null");
      Utils.checkNotNull(this.conf.ports, "Ports cannot be null");
      return new UDPSource(this.conf);
   }
}
