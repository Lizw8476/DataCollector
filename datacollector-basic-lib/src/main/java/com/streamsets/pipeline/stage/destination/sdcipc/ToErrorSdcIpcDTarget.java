package com.streamsets.pipeline.stage.destination.sdcipc;

import com.streamsets.pipeline.api.ErrorStage;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.HideStage;
import com.streamsets.pipeline.api.PipelineLifecycleStage;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.HideStage.Type;

@StageDef(
   version = 3,
   label = "Write to Another Pipeline",
   description = "",
   icon = "",
   onlineHelpRefUrl = "index.html?contextID=concept_kgc_l4y_5r",
   upgrader = SdcIpcTargetUpgrader.class,
   upgraderDef = "upgrader/ToErrorSdcIpcDTarget.yaml"
)
@HideConfigs(
   preconditions = true,
   onErrorRecord = true,
   value = {"config.tlsConfigBean.useRemoteKeyStore", "config.tlsConfigBean.keyStoreFilePath", "config.tlsConfigBean.privateKey", "config.tlsConfigBean.certificateChain", "config.tlsConfigBean.keyStoreType", "config.tlsConfigBean.keyStorePassword", "config.tlsConfigBean.keyStoreAlgorithm"}
)
@ErrorStage
@PipelineLifecycleStage
@HideStage({Type.ERROR_STAGE, Type.LIFECYCLE_STAGE})
@GenerateResourceBundle
public class ToErrorSdcIpcDTarget extends SdcIpcDTarget {
}
