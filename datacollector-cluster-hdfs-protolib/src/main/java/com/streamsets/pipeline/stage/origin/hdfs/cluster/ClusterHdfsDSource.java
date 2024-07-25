package com.streamsets.pipeline.stage.origin.hdfs.cluster;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ErrorListener;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.HideConfigs;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.base.configurablestage.DClusterSourceOffsetCommitter;
import com.streamsets.pipeline.api.impl.ClusterSource;

/** @deprecated */
@StageDef(
   version = 7,
   label = "Hadoop FS",
   description = "Reads data from Hadoop file system",
   execution = {ExecutionMode.CLUSTER_BATCH, ExecutionMode.EMR_BATCH},
   libJarsRegex = {"avro-\\d+.*", "avro-mapred.*"},
   icon = "hdfs.png",
   privateClassLoader = true,
   recordsByRef = true,
   beta = true,
   upgrader = ClusterHdfsSourceUpgrader.class,
   upgraderDef = "upgrader/ClusterHdfsDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_hgl_vgn_vs",
   tags = {"HDFS", "Hadoop", "File", "FileSystem", "FS"}
)
@Deprecated
@ConfigGroups(Groups.class)
@HideConfigs({"clusterHDFSConfigBean.dataFormatConfig.compression", "clusterHDFSConfigBean.dataFormatConfig.compressionLibrary", "clusterHDFSConfigBean.dataFormatConfig.includeCustomDelimiterInTheText", "clusterHDFSConfigBean.dataFormatConfig.csvParser"})
@GenerateResourceBundle
public class ClusterHdfsDSource extends DClusterSourceOffsetCommitter implements ErrorListener {
   private Source clusterHDFSSource;
   @ConfigDefBean
   public ClusterHdfsConfigBean clusterHDFSConfigBean;

   protected Source createSource() {
      this.clusterHDFSSource = new ClusterHdfsSource(this.clusterHDFSConfigBean);
      return this.clusterHDFSSource;
   }

   public Source getSource() {
      return this.clusterHDFSSource;
   }

   public void errorNotification(Throwable throwable) {
      ErrorListener source = (ErrorListener)this.getSource();
      if (source != null) {
         source.errorNotification(throwable);
      }

   }

   public void shutdown() {
      ClusterSource source = (ClusterSource)this.getSource();
      if (source != null) {
         source.shutdown();
      }

   }
}
