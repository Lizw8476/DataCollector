package com.streamsets.pipeline.stage.aerospikeclient;

import com.streamsets.pipeline.api.Label;

public enum AerospikeConnectionGroups implements Label {
   AEROSPIKE("Aerospike"),
   DATA("Data"),
   ADVANCED("Advanced");

   private final String label;

   private AerospikeConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AerospikeConnectionGroups[] $values() {
      return new AerospikeConnectionGroups[]{AEROSPIKE, DATA, ADVANCED};
   }
}
