package com.streamsets.pipeline.stage.origin.cdc.maprdb;

public enum MaprDBCDCOperationType {
   INSERT(1),
   UPDATE(3),
   DELETE(2);

   final int code;

   private MaprDBCDCOperationType(int code) {
      this.code = code;
   }

   // $FF: synthetic method
   private static MaprDBCDCOperationType[] $values() {
      return new MaprDBCDCOperationType[]{INSERT, UPDATE, DELETE};
   }
}
