package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common;

import com.streamsets.pipeline.api.Label;

public enum Wal2JsonFormatValues implements Label {
   TRANSACTION("Transaction", false, 1),
   CHUNKED_TRANSACTION("Chunked Transaction", true, 1),
   OPERATION("Operation", false, 2);

   private final String label;
   private final boolean chunked;
   private final int version;

   private Wal2JsonFormatValues(String label, boolean chunked, int version) {
      this.label = label;
      this.chunked = chunked;
      this.version = version;
   }

   public String getLabel() {
      return this.label;
   }

   public boolean isChunked() {
      return this.chunked;
   }

   public int getVersion() {
      return this.version;
   }

   // $FF: synthetic method
   private static Wal2JsonFormatValues[] $values() {
      return new Wal2JsonFormatValues[]{TRANSACTION, CHUNKED_TRANSACTION, OPERATION};
   }
}
