package com.streamsets.pipeline.stage.common;

import com.streamsets.pipeline.api.Label;

public enum GoogleConnectionGroups implements Label {
   CREDENTIALS("Credentials");

   private final String label;

   private GoogleConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static GoogleConnectionGroups[] $values() {
      return new GoogleConnectionGroups[]{CREDENTIALS};
   }
}
