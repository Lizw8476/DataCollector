package com.streamsets.pipeline.api.service.dataformats;

import com.streamsets.pipeline.api.Label;

public enum WholeFileExistsAction implements Label {
   TO_ERROR("Send to Error"),
   OVERWRITE("Overwrite");

   private final String label;

   private WholeFileExistsAction(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static WholeFileExistsAction[] $values() {
      return new WholeFileExistsAction[]{TO_ERROR, OVERWRITE};
   }
}
