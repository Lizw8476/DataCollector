package com.streamsets.pipeline.stage.origin.logtail;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum FileTailOutputStreams implements Label {
   DATA("Data"),
   METADATA("Metadata");

   private final String label;

   private FileTailOutputStreams(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static FileTailOutputStreams[] $values() {
      return new FileTailOutputStreams[]{DATA, METADATA};
   }
}
