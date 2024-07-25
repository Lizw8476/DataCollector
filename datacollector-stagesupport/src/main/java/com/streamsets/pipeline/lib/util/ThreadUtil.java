package com.streamsets.pipeline.lib.util;

public class ThreadUtil {
   private ThreadUtil() {
   }

   public static boolean sleep(long milliseconds) {
      boolean interrupted = Thread.interrupted();
      if (!interrupted) {
         try {
            Thread.sleep(milliseconds);
         } catch (InterruptedException var4) {
            interrupted = true;
            Thread.interrupted();
         }
      }

      return !interrupted;
   }
}
