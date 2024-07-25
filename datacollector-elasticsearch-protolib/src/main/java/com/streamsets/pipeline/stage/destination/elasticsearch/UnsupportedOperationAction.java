package com.streamsets.pipeline.stage.destination.elasticsearch;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum UnsupportedOperationAction implements Label {
   DISCARD("Discard"),
   SEND_TO_ERROR("Send to Error"),
   USE_DEFAULT("Use Default Operation");

   private final String label;

   private UnsupportedOperationAction(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static UnsupportedOperationAction[] $values() {
      return new UnsupportedOperationAction[]{DISCARD, SEND_TO_ERROR, USE_DEFAULT};
   }
}
