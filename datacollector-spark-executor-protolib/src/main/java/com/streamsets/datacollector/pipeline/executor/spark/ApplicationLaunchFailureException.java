package com.streamsets.datacollector.pipeline.executor.spark;

public class ApplicationLaunchFailureException extends Exception {
   public ApplicationLaunchFailureException() {
   }

   public ApplicationLaunchFailureException(Throwable cause) {
      super(cause);
   }

   public ApplicationLaunchFailureException(String msg) {
      super(msg);
   }

   public ApplicationLaunchFailureException(String msg, Throwable cause) {
      super(msg, cause);
   }
}
