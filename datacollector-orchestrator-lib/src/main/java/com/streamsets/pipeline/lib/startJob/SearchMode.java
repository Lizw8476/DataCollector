package com.streamsets.pipeline.lib.startJob;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum SearchMode implements Label {
   EQUALS("Equals"),
   STARTS_WITH("Starts with"),
   CONTAINS_UNIQUE("Contains (Single Match)"),
   CONTAINS_MULTIPLE("Contains (Multiple Matches)");

   private final String label;

   private SearchMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static SearchMode[] $values() {
      return new SearchMode[]{EQUALS, STARTS_WITH, CONTAINS_UNIQUE, CONTAINS_MULTIPLE};
   }
}
