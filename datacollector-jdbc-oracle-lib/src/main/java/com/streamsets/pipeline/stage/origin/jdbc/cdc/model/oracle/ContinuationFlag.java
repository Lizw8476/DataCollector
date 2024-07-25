package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle;

public enum ContinuationFlag {
   NO_MORE_ROWS(Short.valueOf((short)0)),
   MORE_ROWS(Short.valueOf((short)1));

   public final Short code;

   private ContinuationFlag(Short code) {
      this.code = code;
   }

   public Short getCode() {
      return this.code;
   }

   // $FF: synthetic method
   private static ContinuationFlag[] $values() {
      return new ContinuationFlag[]{NO_MORE_ROWS, MORE_ROWS};
   }
}
