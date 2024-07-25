package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain;

public enum HaltBaseline {
   SERVER,
   DATABASE;

   // $FF: synthetic method
   private static HaltBaseline[] $values() {
      return new HaltBaseline[]{SERVER, DATABASE};
   }
}
