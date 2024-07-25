package com.streamsets.datacollector.json;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public enum EngineStatus {
   OK,
   ERROR,
   SHUTDOWN;

   // $FF: synthetic method
   private static EngineStatus[] $values() {
      return new EngineStatus[]{OK, ERROR, SHUTDOWN};
   }
}
