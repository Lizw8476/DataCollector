package com.streamsets.pipeline.stage.processor.splitter;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum TooManySplitsAction implements Label {
   TO_LAST_FIELD("Put Remaining Text in Last Field"),
   TO_LIST("Store Remaining Splits as List");

   private final String label;

   private TooManySplitsAction(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static TooManySplitsAction[] $values() {
      return new TooManySplitsAction[]{TO_LAST_FIELD, TO_LIST};
   }
}
