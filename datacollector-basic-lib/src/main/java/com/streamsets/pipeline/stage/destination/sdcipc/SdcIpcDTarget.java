package com.streamsets.pipeline.stage.destination.sdcipc;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.configurablestage.DTarget;

/** @deprecated */
@StageDef(
   version = 3,
   label = "SDC RPC",
   description = "Sends records via SDC RPC to a Data Collector pipeline that uses an SDC RPC origin",
   icon = "sdcipc.png",
   beta = true,
   onlineHelpRefUrl = "index.html?contextID=task_nbl_r2x_dt",
   upgrader = SdcIpcTargetUpgrader.class,
   upgraderDef = "upgrader/SdcIpcDTarget.yaml"
)
@ConfigGroups(Groups.class)
@HideConfigs({"config.tlsConfigBean.useRemoteKeyStore", "config.tlsConfigBean.keyStoreFilePath", "config.tlsConfigBean.privateKey", "config.tlsConfigBean.certificateChain", "config.tlsConfigBean.keyStoreType", "config.tlsConfigBean.keyStorePassword", "config.tlsConfigBean.keyStoreAlgorithm"})
@Deprecated
@GenerateResourceBundle
public class SdcIpcDTarget extends DTarget {
   @ConfigDefBean
   public Configs config;

   protected Target createTarget() {
      return new SdcIpcTarget(this.config);
   }
}
