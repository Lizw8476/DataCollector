package com.streamsets.pipeline.stage.origin.http;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum PaginationMode implements Label {
   NONE("None"),
   LINK_HEADER("Link HTTP Header"),
   LINK_FIELD("Link in Response Field"),
   BY_PAGE("By Page Number"),
   BY_OFFSET("By Offset Number");

   private final String label;

   private PaginationMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static PaginationMode[] $values() {
      return new PaginationMode[]{NONE, LINK_HEADER, LINK_FIELD, BY_PAGE, BY_OFFSET};
   }
}
