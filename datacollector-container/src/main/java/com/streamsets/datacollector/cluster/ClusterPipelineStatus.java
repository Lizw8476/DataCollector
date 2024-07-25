package com.streamsets.datacollector.cluster;

public enum ClusterPipelineStatus {
   STARTING("STARTING"),
   RUNNING("RUNNING"),
   SUCCEEDED("SUCCEEDED"),
   FAILED("FAILED"),
   KILLED("KILLED");

   private final String state;

   private ClusterPipelineStatus(String state) {
      this.state = state;
   }

   public String getState() {
      return this.state;
   }

   // $FF: synthetic method
   private static ClusterPipelineStatus[] $values() {
      return new ClusterPipelineStatus[]{STARTING, RUNNING, SUCCEEDED, FAILED, KILLED};
   }
}
