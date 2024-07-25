package com.streamsets.pipeline.stage.aerospikeclient;

import com.streamsets.pipeline.api.Label;

public enum AerospikeAuthMode implements Label {
   EXTERNAL("External"),
   EXTERNAL_INSECURE("External Insecure"),
   INTERNAL("Internal");

   private final String label;

   private AerospikeAuthMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AerospikeAuthMode[] $values() {
      return new AerospikeAuthMode[]{EXTERNAL, EXTERNAL_INSECURE, INTERNAL};
   }
}
