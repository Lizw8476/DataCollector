package com.streamsets.pipeline.stage.origin.opcua;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DPushSource;

@StageDef(
   version = 7,
   label = "OPC UA Client",
   description = "Uses an OPC UA Client to read data from an OPC UA Server.",
   icon = "opcua.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   onlineHelpRefUrl = "index.html?contextID=task_bqt_mx3_h1b",
   upgrader = OpcUaClientSourceUpgrader.class,
   upgraderDef = "upgrader/OpcUaClientDSource.yaml",
   tags = {"OPC", "UA"}
)
@ConfigGroups(Groups.class)
@HideConfigs({"conf.connection.tlsConfig.useRemoteTrustStore", "conf.connection.tlsConfig.trustStoreFilePath", "conf.connection.tlsConfig.trustedCertificates", "conf.connection.tlsConfig.trustStoreType", "conf.connection.tlsConfig.trustStorePassword", "conf.connection.tlsConfig.trustStoreAlgorithm"})
@GenerateResourceBundle
public class OpcUaClientDSource extends DPushSource {
   @ConfigDefBean
   public OpcUaClientSourceConfigBean conf;

   protected PushSource createPushSource() {
      return new OpcUaClientSource(this.conf);
   }
}
