package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.Label;

public enum DuplicateKeyAction implements Label {
   IGNORE("Ignore", "IGNORE"),
   REPLACE("Replace", "REPLACE");

   private final String label;
   private final String keyword;

   private DuplicateKeyAction(String label, String keyword) {
      this.label = label;
      this.keyword = keyword;
   }

   public String getLabel() {
      return this.label;
   }

   public String getKeyword() {
      return this.keyword;
   }

   // $FF: synthetic method
   private static DuplicateKeyAction[] $values() {
      return new DuplicateKeyAction[]{IGNORE, REPLACE};
   }
}
