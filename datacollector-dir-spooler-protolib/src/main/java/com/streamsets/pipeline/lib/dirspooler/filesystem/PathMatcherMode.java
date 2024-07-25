package com.streamsets.pipeline.lib.dirspooler.filesystem;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum PathMatcherMode implements Label {
   GLOB("Glob"),
   REGEX("Regular Expression");

   private final String label;

   private PathMatcherMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static PathMatcherMode[] $values() {
      return new PathMatcherMode[]{GLOB, REGEX};
   }
}
