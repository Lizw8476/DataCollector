package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector;

public enum ColumnSupport {
   SUPPORTED("yes"),
   UNSUPPORTED("no");

   public final String caption;

   private ColumnSupport(String caption) {
      this.caption = caption;
   }

   // $FF: synthetic method
   private static ColumnSupport[] $values() {
      return new ColumnSupport[]{SUPPORTED, UNSUPPORTED};
   }
}
