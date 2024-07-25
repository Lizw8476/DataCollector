package com.streamsets.pipeline.stage.origin.jdbc.cdc.threading;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;

public class ThreadUncaughtExceptionHandler extends GenericExceptionHandler implements Thread.UncaughtExceptionHandler {
   public ThreadUncaughtExceptionHandler(OracleCDCOriginRealm realm) {
      super(realm);
   }

   public void uncaughtException(Thread thread, Throwable throwable) {
      this.handle(throwable);
   }
}
