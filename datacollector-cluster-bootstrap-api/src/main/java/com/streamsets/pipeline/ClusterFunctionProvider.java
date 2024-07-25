package com.streamsets.pipeline;

import com.streamsets.pipeline.impl.ClusterFunction;
import org.apache.spark.SparkEnv;
import org.apache.spark.TaskContext;

public class ClusterFunctionProvider {
   private static ClusterFunction clusterFunction;

   private ClusterFunctionProvider() {
   }

   public static synchronized ClusterFunction getClusterFunction() throws Exception {
      if (clusterFunction == null) {
         clusterFunction = (ClusterFunction)BootstrapCluster.getClusterFunction(BootstrapCluster.getProperties().getProperty("cluster.pipeline.name") + "-" + TaskContext.get().partitionId() + "-" + SparkEnv.get().executorId());
      }

      return clusterFunction;
   }
}
