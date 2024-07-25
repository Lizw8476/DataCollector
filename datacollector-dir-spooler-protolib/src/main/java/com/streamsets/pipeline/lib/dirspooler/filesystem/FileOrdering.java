package com.streamsets.pipeline.lib.dirspooler.filesystem;

import com.streamsets.pipeline.api.Label;

public enum FileOrdering implements Label {
   TIMESTAMP("Last Modified Timestamp"),
   LEXICOGRAPHICAL("Lexicographically Ascending File Names");

   private final String label;

   private FileOrdering(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static FileOrdering[] $values() {
      return new FileOrdering[]{TIMESTAMP, LEXICOGRAPHICAL};
   }
}
