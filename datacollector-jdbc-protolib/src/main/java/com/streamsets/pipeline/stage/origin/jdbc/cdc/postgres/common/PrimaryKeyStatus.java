package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common;

public enum PrimaryKeyStatus {
   OLD,
   NEW;

   // $FF: synthetic method
   private static PrimaryKeyStatus[] $values() {
      return new PrimaryKeyStatus[]{OLD, NEW};
   }
}
