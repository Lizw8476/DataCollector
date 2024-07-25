package com.streamsets.pipeline.stage.origin.maprfs;

import com.streamsets.pipeline.stage.origin.hdfs.cluster.ClusterHdfsConfigBean;
import com.streamsets.pipeline.stage.origin.hdfs.cluster.ClusterHdfsSource;

public class ClusterMapRFSSource extends ClusterHdfsSource {
   public ClusterMapRFSSource(ClusterHdfsConfigBean clusterHDFSConfigBean) {
      super(clusterHDFSConfigBean);
   }

   protected boolean shouldHadoopConfigsExist() {
      return false;
   }

   protected boolean isURIAuthorityRequired() {
      return false;
   }
}
