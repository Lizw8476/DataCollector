package com.streamsets.pipeline.stage.destination.fifo;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   NAMED_PIPE("Named Pipe"),
   DATA_FORMAT("Data Format");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{NAMED_PIPE, DATA_FORMAT};
   }
}
