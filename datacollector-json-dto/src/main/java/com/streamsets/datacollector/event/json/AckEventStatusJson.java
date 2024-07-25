package com.streamsets.datacollector.event.json;

public enum AckEventStatusJson {
   SUCCESS,
   ERROR,
   IGNORE;

   // $FF: synthetic method
   private static AckEventStatusJson[] $values() {
      return new AckEventStatusJson[]{SUCCESS, ERROR, IGNORE};
   }
}
