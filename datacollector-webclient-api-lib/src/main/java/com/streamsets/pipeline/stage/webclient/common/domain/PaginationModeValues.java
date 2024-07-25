package com.streamsets.pipeline.stage.webclient.common.domain;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum PaginationModeValues implements Label {
   None("None", PaginationMode.NONE),
   LinkInHeader("Link in Header", PaginationMode.LINKED),
   LinkInBody("Link in Body", PaginationMode.LINKED),
   Page("Page", PaginationMode.INCREMENTAL),
   Offset("Offset in Header", PaginationMode.INCREMENTAL);

   private final String label;
   private final PaginationMode mode;

   private PaginationModeValues(String label, PaginationMode mode) {
      this.label = label;
      this.mode = mode;
   }

   public String getLabel() {
      return this.label;
   }

   public PaginationMode getMode() {
      return this.mode;
   }

   // $FF: synthetic method
   private static PaginationModeValues[] $values() {
      return new PaginationModeValues[]{None, LinkInHeader, LinkInBody, Page, Offset};
   }
}
