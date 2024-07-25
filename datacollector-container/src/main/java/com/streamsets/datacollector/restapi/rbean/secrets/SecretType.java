package com.streamsets.datacollector.restapi.rbean.secrets;

public enum SecretType {
   TEXT,
   FILE;

   // $FF: synthetic method
   private static SecretType[] $values() {
      return new SecretType[]{TEXT, FILE};
   }
}
