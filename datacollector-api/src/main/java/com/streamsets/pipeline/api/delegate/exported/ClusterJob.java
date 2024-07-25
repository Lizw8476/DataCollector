package com.streamsets.pipeline.api.delegate.exported;

import java.io.IOException;
import java.util.List;
import java.util.Properties;

public interface ClusterJob {
   Client getClient(Properties var1);

   public interface Client {
      default String createCluster(String clusterName) {
         return null;
      }

      default void terminateCluster(String clusterId) {
      }

      default String getActiveCluster(String clusterName) {
         return null;
      }

      Properties getClusterStatus(String var1);

      List uploadJobFiles(Properties var1, List var2) throws IOException;

      void deleteJobFiles(Properties var1) throws IOException;

      Properties submitJob(Properties var1) throws IOException;

      Properties getJobStatus(Properties var1) throws IOException;

      void terminateJob(Properties var1) throws IOException;
   }
}
