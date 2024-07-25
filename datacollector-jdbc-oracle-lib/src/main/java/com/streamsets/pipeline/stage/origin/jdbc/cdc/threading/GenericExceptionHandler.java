package com.streamsets.pipeline.stage.origin.jdbc.cdc.threading;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.DisruptorError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;

public class GenericExceptionHandler {
   private final OracleCDCOriginRealm realm;

   public GenericExceptionHandler(OracleCDCOriginRealm realm) {
      this.realm = realm;
   }

   protected void handle(Throwable exception) {
      try {
         this.realm.setDisruptorError(new DisruptorError(Thread.currentThread().getName(), exception));
         this.realm.teardown();
      } catch (Throwable var3) {
      }

   }
}
