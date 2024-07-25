package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.Label;

public enum DecimalScaleRoundingStrategy implements Label {
   ROUND_UP("Round up", 0),
   ROUND_DOWN("Round Down", 1),
   ROUND_CEILING("Round Ceil", 2),
   ROUND_FLOOR("Round Floor", 3),
   ROUND_HALF_UP("Round Half Up", 4),
   ROUND_HALF_DOWN("Round Half Down", 5),
   ROUND_HALF_EVEN("Round Half Even", 6),
   ROUND_UNNECESSARY("Round Unnecessary", 7);

   private String label;
   private int roundingStrategy;

   private DecimalScaleRoundingStrategy(String label, int roundingStrategy) {
      this.label = label;
      this.roundingStrategy = roundingStrategy;
   }

   public String getLabel() {
      return this.label;
   }

   public int getRoundingStrategy() {
      return this.roundingStrategy;
   }

   // $FF: synthetic method
   private static DecimalScaleRoundingStrategy[] $values() {
      return new DecimalScaleRoundingStrategy[]{ROUND_UP, ROUND_DOWN, ROUND_CEILING, ROUND_FLOOR, ROUND_HALF_UP, ROUND_HALF_DOWN, ROUND_HALF_EVEN, ROUND_UNNECESSARY};
   }
}
