package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

import com.streamsets.pipeline.api.Label;

public enum PseudocolumnType implements Label {
   STANDARD("Standard Query"),
   HIERARCHICAL("Hierarchical Query"),
   SEQUENCE("Sequence"),
   VERSION("Version Query");

   private final String label;

   private PseudocolumnType(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static PseudocolumnType[] $values() {
      return new PseudocolumnType[]{STANDARD, HIERARCHICAL, SEQUENCE, VERSION};
   }
}
