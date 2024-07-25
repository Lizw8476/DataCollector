package com.streamsets.datacollector.runner;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableSet;
import com.streamsets.datacollector.util.LambdaUtil;
import com.streamsets.pipeline.api.delegate.StageLibraryDelegate;
import com.streamsets.pipeline.api.delegate.exported.ClusterJob;
import java.io.IOException;
import java.util.List;
import java.util.Properties;
import java.util.Set;

public class StageLibraryDelegateRuntime implements Runnable, ClusterJob {
   private static Set SUPPORTED_DELEGATES = ImmutableSet.of(Runnable.class, ClusterJob.class);
   private ClassLoader classLoader;
   private StageLibraryDelegate wrapped;

   public static boolean supports(Class exportedInterface) {
      return SUPPORTED_DELEGATES.contains(exportedInterface);
   }

   public StageLibraryDelegateRuntime(ClassLoader classLoader, StageLibraryDelegate wrapped) {
      this.classLoader = classLoader;
      this.wrapped = wrapped;
   }

   @VisibleForTesting
   public StageLibraryDelegate getWrapped() {
      return this.wrapped;
   }

   public void run() {
      LambdaUtil.privilegedWithClassLoader(this.classLoader, () -> {
         ((Runnable)this.wrapped).run();
         return null;
      });
   }

   public ClusterJob.Client getClient(Properties clusterProps) {
      ClusterJob.Client client = (ClusterJob.Client)LambdaUtil.privilegedWithClassLoader(this.classLoader, () -> {
         return ((ClusterJob)this.wrapped).getClient(clusterProps);
      });
      return new ClientImpl(client);
   }

   private class ClientImpl implements ClusterJob.Client {
      private final ClusterJob.Client client;

      public ClientImpl(ClusterJob.Client client) {
         this.client = client;
      }

      public String createCluster(String clusterName) {
         return (String)LambdaUtil.privilegedWithClassLoader(StageLibraryDelegateRuntime.this.classLoader, () -> {
            return this.client.createCluster(clusterName);
         });
      }

      public void terminateCluster(String clusterId) {
         LambdaUtil.privilegedWithClassLoader(StageLibraryDelegateRuntime.this.classLoader, () -> {
            this.client.terminateCluster(clusterId);
            return null;
         });
      }

      public String getActiveCluster(String clusterName) {
         return (String)LambdaUtil.privilegedWithClassLoader(StageLibraryDelegateRuntime.this.classLoader, () -> {
            return this.client.getActiveCluster(clusterName);
         });
      }

      public Properties getClusterStatus(String clusterId) {
         return (Properties)LambdaUtil.privilegedWithClassLoader(StageLibraryDelegateRuntime.this.classLoader, () -> {
            return this.client.getClusterStatus(clusterId);
         });
      }

      public List uploadJobFiles(Properties jobProps, List files) throws IOException {
         return (List)LambdaUtil.privilegedWithClassLoader(StageLibraryDelegateRuntime.this.classLoader, () -> {
            return this.client.uploadJobFiles(jobProps, files);
         });
      }

      public void deleteJobFiles(Properties jobProps) throws IOException {
         LambdaUtil.privilegedWithClassLoader(StageLibraryDelegateRuntime.this.classLoader, () -> {
            this.client.deleteJobFiles(jobProps);
            return null;
         });
      }

      public Properties submitJob(Properties jobProps) throws IOException {
         return (Properties)LambdaUtil.privilegedWithClassLoader(StageLibraryDelegateRuntime.this.classLoader, () -> {
            return this.client.submitJob(jobProps);
         });
      }

      public Properties getJobStatus(Properties jobProps) throws IOException {
         return (Properties)LambdaUtil.privilegedWithClassLoader(StageLibraryDelegateRuntime.this.classLoader, () -> {
            return this.client.getJobStatus(jobProps);
         });
      }

      public void terminateJob(Properties jobProps) throws IOException {
         LambdaUtil.privilegedWithClassLoader(StageLibraryDelegateRuntime.this.classLoader, () -> {
            this.client.terminateJob(jobProps);
            return null;
         });
      }
   }
}
