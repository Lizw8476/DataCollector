package com.streamsets.pipeline.stage.webclient.common.domain;

public enum PaginationMode {
   NONE,
   LINKED,
   INCREMENTAL;

   // $FF: synthetic method
   private static PaginationMode[] $values() {
      return new PaginationMode[]{NONE, LINKED, INCREMENTAL};
   }
}
