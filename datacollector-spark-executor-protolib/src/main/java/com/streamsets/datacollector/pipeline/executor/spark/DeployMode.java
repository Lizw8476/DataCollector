package com.streamsets.datacollector.pipeline.executor.spark;

import com.streamsets.pipeline.api.Label;

public enum DeployMode implements Label {
   CLIENT("Client"),
   CLUSTER("Cluster");

   private final String label;

   private DeployMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static DeployMode[] $values() {
      return new DeployMode[]{CLIENT, CLUSTER};
   }
}
