package com.streamsets.pipeline.stage.origin.tcp;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;
import com.streamsets.pipeline.api.impl.Utils;

@StageDef(
   version = 8,
   label = "TCP Server",
   description = "Listens for TCP messages on one or more ports",
   icon = "ethernet_multithreaded.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   upgrader = TCPServerSourceUpgrader.class,
   upgraderDef = "upgrader/TCPServerDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_w2y_yb1_4z",
   tags = {"TCP", "Server"}
)
@ConfigGroups(Groups.class)
@HideConfigs({"conf.tlsConfigBean.useRemoteTrustStore", "conf.tlsConfigBean.trustStoreFilePath", "conf.tlsConfigBean.trustedCertificates", "conf.tlsConfigBean.trustStoreType", "conf.tlsConfigBean.trustStorePassword", "conf.tlsConfigBean.trustStoreAlgorithm"})
@GenerateResourceBundle
public class TCPServerDSource extends DPushSource {
   @ConfigDefBean
   public TCPServerSourceConfig conf;

   protected PushSource createPushSource() {
      Utils.checkNotNull(this.conf.tcpMode, "Data format cannot be null");
      Utils.checkNotNull(this.conf.ports, "Ports cannot be null");
      return new TCPServerSource(this.conf);
   }
}
