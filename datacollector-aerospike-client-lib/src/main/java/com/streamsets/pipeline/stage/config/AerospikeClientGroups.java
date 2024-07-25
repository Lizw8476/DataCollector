package com.streamsets.pipeline.stage.config;

import com.streamsets.pipeline.api.Label;

public enum AerospikeClientGroups implements Label {
   AEROSPIKE("Aerospike"),
   DATA("Data"),
   ADVANCED("Advanced");

   private final String label;

   private AerospikeClientGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AerospikeClientGroups[] $values() {
      return new AerospikeClientGroups[]{AEROSPIKE, DATA, ADVANCED};
   }
}
