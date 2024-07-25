package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

import com.streamsets.pipeline.api.Label;

public enum BufferingValues implements Label {
   IN_MEMORY("In Memory"),
   ON_DISK("On Disk");

   private final String label;

   private BufferingValues(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static BufferingValues[] $values() {
      return new BufferingValues[]{IN_MEMORY, ON_DISK};
   }
}
