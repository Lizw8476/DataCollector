package com.streamsets.pipeline.lib.jdbc.multithread;

import com.streamsets.pipeline.api.Label;

public enum OffsetComparisonType implements Label {
   MINIMUM("Get minimum of the values from the provided maps"),
   MAXIMUM("Get maximum of the values from the provided maps");

   private final String label;

   private OffsetComparisonType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static OffsetComparisonType[] $values() {
      return new OffsetComparisonType[]{MINIMUM, MAXIMUM};
   }
}
