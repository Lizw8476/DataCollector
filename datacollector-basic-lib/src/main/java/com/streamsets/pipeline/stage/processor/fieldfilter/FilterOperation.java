package com.streamsets.pipeline.stage.processor.fieldfilter;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum FilterOperation implements Label {
   KEEP("Keep Listed Fields"),
   REMOVE("Remove Listed Fields"),
   REMOVE_NULL("Remove Listed Fields If Their Values Are Null"),
   REMOVE_EMPTY("Remove Listed Fields If Their Values Are Empty String"),
   REMOVE_NULL_EMPTY("Remove Listed Fields If Their Values Are Null or Empty String"),
   REMOVE_CONSTANT("Remove Listed Fields If Their Values Are The Given Constant");

   private String label;

   private FilterOperation(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static FilterOperation[] $values() {
      return new FilterOperation[]{KEEP, REMOVE, REMOVE_NULL, REMOVE_EMPTY, REMOVE_NULL_EMPTY, REMOVE_CONSTANT};
   }
}
