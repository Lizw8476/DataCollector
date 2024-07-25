package com.streamsets.pipeline.stage.origin.sdcipcwithbuffer;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DSourceOffsetCommitter;
import com.streamsets.pipeline.stage.origin.sdcipc.Configs;

@StageDef(
   version = 4,
   label = "Dev SDC RPC with Buffering",
   description = "Receives records via SDC RPC from a Data Collector pipeline that uses an SDC RPC destination. It buffers records in memory/disk. In case of failure/stop records may be lost.",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   icon = "dev.png",
   onlineHelpRefUrl = "index.html?contextID=concept_czx_ktn_ht",
   upgrader = SdcIpcWithDiskBufferSourceUpgrader.class,
   upgraderDef = "upgrader/SdcIpcWithDiskBufferDSource.yaml"
)
@ConfigGroups(Groups.class)
@HideConfigs({"configs.tlsConfigBean.useRemoteTrustStore", "configs.tlsConfigBean.trustStoreFilePath", "configs.tlsConfigBean.trustedCertificates", "configs.tlsConfigBean.trustStoreType", "configs.tlsConfigBean.trustStorePassword", "configs.tlsConfigBean.trustStoreAlgorithm"})
@GenerateResourceBundle
public class SdcIpcWithDiskBufferDSource extends DSourceOffsetCommitter {
   @ConfigDefBean
   public Configs configs;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "900",
      label = "Max Fragments in Memory",
      displayPosition = 100,
      group = "ADVANCED",
      min = 1L,
      max = 10000L
   )
   public int maxFragmentsInMemory;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "100",
      label = "Max Disk Buffer (MB)",
      displayPosition = 110,
      group = "ADVANCED",
      min = 1L,
      max = 10000L
   )
   public int maxDiskBufferMB;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Wait Time for Empty Batches (millisecs)",
      displayPosition = 120,
      group = "ADVANCED",
      min = 1L,
      max = 10000L
   )
   public long waitTimeForEmptyBatches;

   protected Source createSource() {
      return new SdcIpcWithDiskBufferSource(this.configs, this.maxFragmentsInMemory, this.maxDiskBufferMB, this.waitTimeForEmptyBatches);
   }
}
