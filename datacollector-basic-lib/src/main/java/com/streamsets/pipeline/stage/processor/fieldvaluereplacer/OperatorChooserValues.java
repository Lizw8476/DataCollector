package com.streamsets.pipeline.stage.processor.fieldvaluereplacer;

import com.streamsets.pipeline.api.Label;

public enum OperatorChooserValues implements Label {
   LESS_THAN("<"),
   EQUALS("="),
   GREATER_THAN(">"),
   ALL("ALL");

   private final String label;

   private OperatorChooserValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static OperatorChooserValues[] $values() {
      return new OperatorChooserValues[]{LESS_THAN, EQUALS, GREATER_THAN, ALL};
   }
}
