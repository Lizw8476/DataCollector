package com.streamsets.pipeline.stage.destination.snowflake;

import com.streamsets.pipeline.api.Label;

public enum SnowflakeCopyOnErrorPipeOptions implements Label {
   DEFAULT("Default"),
   CONTINUE("Continue"),
   SKIP_FILE("Skip File");

   private final String label;

   private SnowflakeCopyOnErrorPipeOptions(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static SnowflakeCopyOnErrorPipeOptions[] $values() {
      return new SnowflakeCopyOnErrorPipeOptions[]{DEFAULT, CONTINUE, SKIP_FILE};
   }
}
