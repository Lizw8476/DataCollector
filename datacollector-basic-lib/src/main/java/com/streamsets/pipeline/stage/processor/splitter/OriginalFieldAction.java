package com.streamsets.pipeline.stage.processor.splitter;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum OriginalFieldAction implements Label {
   REMOVE("Remove"),
   KEEP("Keep");

   private final String label;

   private OriginalFieldAction(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static OriginalFieldAction[] $values() {
      return new OriginalFieldAction[]{REMOVE, KEEP};
   }
}
