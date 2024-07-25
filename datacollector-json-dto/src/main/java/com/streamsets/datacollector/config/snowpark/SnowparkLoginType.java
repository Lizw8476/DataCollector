package com.streamsets.datacollector.config.snowpark;

public enum SnowparkLoginType {
   PASSWORD,
   PRIVATE_KEY;

   // $FF: synthetic method
   private static SnowparkLoginType[] $values() {
      return new SnowparkLoginType[]{PASSWORD, PRIVATE_KEY};
   }
}
