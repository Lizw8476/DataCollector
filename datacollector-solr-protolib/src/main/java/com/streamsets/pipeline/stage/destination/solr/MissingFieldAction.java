package com.streamsets.pipeline.stage.destination.solr;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum MissingFieldAction implements Label {
   DISCARD("Discard"),
   TO_ERROR("Send to Error"),
   STOP_PIPELINE("Stop Pipeline");

   private final String label;

   private MissingFieldAction(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static MissingFieldAction[] $values() {
      return new MissingFieldAction[]{DISCARD, TO_ERROR, STOP_PIPELINE};
   }
}
