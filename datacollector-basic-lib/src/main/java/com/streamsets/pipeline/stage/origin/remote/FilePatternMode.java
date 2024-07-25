package com.streamsets.pipeline.stage.origin.remote;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum FilePatternMode implements Label {
   GLOB("Glob"),
   REGEX("Regular Expression");

   private final String label;

   private FilePatternMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static FilePatternMode[] $values() {
      return new FilePatternMode[]{GLOB, REGEX};
   }
}
