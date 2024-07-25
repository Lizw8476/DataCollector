package com.streamsets.pipeline.stage.destination.snowflake;

import com.streamsets.pipeline.api.Label;

public enum SnowflakeCopyOnErrorOptions implements Label {
   DEFAULT("Default"),
   CONTINUE("Continue"),
   SKIP_FILE("Skip File"),
   ABORT_STATEMENT("Abort Statement");

   private final String label;

   private SnowflakeCopyOnErrorOptions(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static SnowflakeCopyOnErrorOptions[] $values() {
      return new SnowflakeCopyOnErrorOptions[]{DEFAULT, CONTINUE, SKIP_FILE, ABORT_STATEMENT};
   }
}
