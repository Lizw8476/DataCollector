package com.streamsets.pipeline.stage.webclient.common.threading;

import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;

public class ThreadUncaughtExceptionHandler implements Thread.UncaughtExceptionHandler {
   private final WebClientRealm realm;

   public ThreadUncaughtExceptionHandler(WebClientRealm realm) {
      this.realm = realm;
   }

   public void uncaughtException(Thread thread, Throwable throwable) {
      this.handle(throwable);
   }

   protected void handle(InterruptedException interruptedException) {
      try {
         Thread.currentThread().interrupt();
         this.realm.teardown();
      } catch (Exception var3) {
      }

   }

   protected void handle(Throwable throwable) {
      try {
         this.realm.teardown();
      } catch (Exception var3) {
      }

   }
}
