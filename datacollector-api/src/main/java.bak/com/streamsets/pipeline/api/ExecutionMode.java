package com.streamsets.pipeline.api;

public enum ExecutionMode implements Label {
   STANDALONE("Standalone"),
   /** @deprecated */
   @Deprecated
   CLUSTER("Cluster"),
   CLUSTER_BATCH("Cluster Batch"),
   CLUSTER_YARN_STREAMING("Cluster Yarn Streaming"),
   CLUSTER_MESOS_STREAMING("Cluster Mesos Streaming"),
   SLAVE("Slave"),
   EDGE("Edge"),
   EMR_BATCH("Cluster EMR Batch"),
   BATCH("Batch"),
   STREAMING("Streaming"),
   SNOWPARK("Snowflake");

   private final String label;

   private ExecutionMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static ExecutionMode[] $values() {
      return new ExecutionMode[]{STANDALONE, CLUSTER, CLUSTER_BATCH, CLUSTER_YARN_STREAMING, CLUSTER_MESOS_STREAMING, SLAVE, EDGE, EMR_BATCH, BATCH, STREAMING, SNOWPARK};
   }
}
