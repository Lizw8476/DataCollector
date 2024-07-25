package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum SparkDeployMode implements Label {
   CLIENT("Client", "client"),
   CLUSTER("Cluster", "cluster");

   private final String label;
   private final String value;

   private SparkDeployMode(String label, String value) {
      this.label = label;
      this.value = value;
   }

   public String getLabel() {
      return this.label;
   }

   public String getValue() {
      return this.value;
   }

   // $FF: synthetic method
   private static SparkDeployMode[] $values() {
      return new SparkDeployMode[]{CLIENT, CLUSTER};
   }
}
