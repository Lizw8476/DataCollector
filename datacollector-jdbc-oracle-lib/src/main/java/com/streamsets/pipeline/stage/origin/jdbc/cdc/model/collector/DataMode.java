package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector;

public enum DataMode {
   EXECUTION,
   PREVIEW;

   // $FF: synthetic method
   private static DataMode[] $values() {
      return new DataMode[]{EXECUTION, PREVIEW};
   }
}
