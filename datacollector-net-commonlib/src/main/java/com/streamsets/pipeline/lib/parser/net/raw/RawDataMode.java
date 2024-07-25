package com.streamsets.pipeline.lib.parser.net.raw;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum RawDataMode implements Label {
   CHARACTER("Character Based (String)"),
   BINARY("Binary (Byte Array)");

   private final String label;

   private RawDataMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static RawDataMode[] $values() {
      return new RawDataMode[]{CHARACTER, BINARY};
   }
}
