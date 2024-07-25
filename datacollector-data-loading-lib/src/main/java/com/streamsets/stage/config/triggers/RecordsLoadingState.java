package com.streamsets.stage.config.triggers;

public enum RecordsLoadingState {
   SUCCESSFUL,
   UNSUCCESSFUL,
   UNKNOWN;

   // $FF: synthetic method
   private static RecordsLoadingState[] $values() {
      return new RecordsLoadingState[]{SUCCESSFUL, UNSUCCESSFUL, UNKNOWN};
   }
}
