package com.streamsets.pipeline.stage.config;

import com.streamsets.pipeline.api.Label;

public enum AerospikeGenerationPolicy implements Label {
   EXPECT_GEN_EQUAL("Generation Must Equal"),
   EXPECT_GEN_GT("Generation Must Exceed"),
   NONE("None");

   private final String label;

   private AerospikeGenerationPolicy(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static AerospikeGenerationPolicy[] $values() {
      return new AerospikeGenerationPolicy[]{EXPECT_GEN_EQUAL, EXPECT_GEN_GT, NONE};
   }
}
