package com.streamsets.datacollector.callback;

public enum CallbackObjectType {
   METRICS,
   ERROR,
   STATE,
   OFFSET,
   PREVIEW_INFO,
   PREVIEW_OUTPUT,
   ENGINE_EVENT,
   LINEAGE_EVENT;

   // $FF: synthetic method
   private static CallbackObjectType[] $values() {
      return new CallbackObjectType[]{METRICS, ERROR, STATE, OFFSET, PREVIEW_INFO, PREVIEW_OUTPUT, ENGINE_EVENT, LINEAGE_EVENT};
   }
}
