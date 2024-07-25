package com.streamsets.stage.config.data.fileformat;

import com.streamsets.pipeline.api.Label;

public enum QuotingMode implements Label {
   QUOTED("Quoted"),
   ESCAPED("Escaped"),
   BOTH("Both");

   private final String label;

   private QuotingMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static QuotingMode[] $values() {
      return new QuotingMode[]{QUOTED, ESCAPED, BOTH};
   }
}
