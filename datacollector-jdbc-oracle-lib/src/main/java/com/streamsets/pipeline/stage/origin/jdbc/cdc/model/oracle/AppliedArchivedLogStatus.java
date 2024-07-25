package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle;

public enum AppliedArchivedLogStatus {
   YES("YES"),
   NO("NO"),
   IN_MEMORY("IN-MEMORY");

   private final String status;

   private AppliedArchivedLogStatus(String status) {
      this.status = status;
   }

   public String getStatus() {
      return this.status;
   }

   // $FF: synthetic method
   private static AppliedArchivedLogStatus[] $values() {
      return new AppliedArchivedLogStatus[]{YES, NO, IN_MEMORY};
   }
}
