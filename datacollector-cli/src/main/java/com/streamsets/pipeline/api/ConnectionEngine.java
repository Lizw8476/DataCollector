package com.streamsets.pipeline.api;

public enum ConnectionEngine {
   COLLECTOR,
   TRANSFORMER;

   // $FF: synthetic method
   private static ConnectionEngine[] $values() {
      return new ConnectionEngine[]{COLLECTOR, TRANSFORMER};
   }
}
