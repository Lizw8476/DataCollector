package com.streamsets.pipeline.stage.origin.maprfs;

import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.stage.origin.hdfs.cluster.ClusterHdfsDSource;

/** @deprecated */
@StageDef(
   version = 1,
   label = "MapR FS",
   description = "Reads from a MapR filesystem",
   execution = {ExecutionMode.CLUSTER_BATCH},
   libJarsRegex = {"avro-\\d+.*", "avro-mapred.*"},
   icon = "mapr_xd.png",
   beta = true,
   privateClassLoader = false,
   upgraderDef = "upgrader/ClusterMapRFSDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_h2p_mb4_lx"
)
@HideConfigs({"clusterHDFSConfigBean.dataFormatConfig.compression", "clusterHDFSConfigBean.dataFormatConfig.compressionLibrary", "clusterHDFSConfigBean.dataFormatConfig.includeCustomDelimiterInTheText"})
@Deprecated
@GenerateResourceBundle
public class ClusterMapRFSDSource extends ClusterHdfsDSource {
   private Source clusterMapRFSSource;

   protected Source createSource() {
      if (this.clusterHDFSConfigBean.hdfsUri == null || this.clusterHDFSConfigBean.hdfsUri.isEmpty()) {
         this.clusterHDFSConfigBean.hdfsUri = "maprfs:///";
      }

      this.clusterMapRFSSource = new ClusterMapRFSSource(this.clusterHDFSConfigBean);
      return this.clusterMapRFSSource;
   }

   public Source getSource() {
      return this.clusterMapRFSSource;
   }
}
