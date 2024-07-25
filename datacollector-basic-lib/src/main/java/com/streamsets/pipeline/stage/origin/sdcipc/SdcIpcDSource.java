package com.streamsets.pipeline.stage.origin.sdcipc;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DSourceOffsetCommitter;

/** @deprecated */
@StageDef(
   version = 3,
   label = "SDC RPC",
   execution = {ExecutionMode.STANDALONE},
   description = "Receives records via SDC RPC from a Data Collector pipeline that uses an SDC RPC destination",
   icon = "sdcipc.png",
   beta = true,
   onlineHelpRefUrl = "index.html?contextID=task_lxh_1w2_ct",
   upgrader = SdcIpcSourceUpgrader.class,
   recordsByRef = true,
   upgraderDef = "upgrader/SdcIpcDSource.yaml"
)
@ConfigGroups(Groups.class)
@HideConfigs({"configs.tlsConfigBean.useRemoteTrustStore", "configs.tlsConfigBean.trustStoreFilePath", "configs.tlsConfigBean.trustedCertificates", "configs.tlsConfigBean.trustStoreType", "configs.tlsConfigBean.trustStorePassword", "configs.tlsConfigBean.trustStoreAlgorithm"})
@Deprecated
@GenerateResourceBundle
public class SdcIpcDSource extends DSourceOffsetCommitter {
   @ConfigDefBean
   public Configs configs;

   protected Source createSource() {
      return new SdcIpcSource(this.configs);
   }
}
