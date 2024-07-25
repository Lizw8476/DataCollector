package com.streamsets.pipeline.lib.errordetailsretriever;

public class ErrorInformationRetriever {
   private static final String ERROR_CAUSE_SEPARATOR = " - Caused by: ";
   private static final int DEFAULT_ERROR_CAUSE_ITERATIONS = 5;

   private ErrorInformationRetriever() {
   }

   public static String retrieveErrorCause(Throwable error) {
      return retrieveErrorCause(error, 5);
   }

   public static String retrieveErrorCause(Throwable error, int numCauseIterations) {
      StringBuilder cause = new StringBuilder(error.getMessage());
      Throwable errorCause = error.getCause();
      String lastErrorCause = error.getMessage();

      for(int i = 0; i < numCauseIterations && errorCause != null && errorCause.getMessage() != null && !errorCause.getMessage().equals(lastErrorCause); ++i) {
         lastErrorCause = errorCause.getMessage();
         cause.append(" - Caused by: ");
         cause.append(lastErrorCause);
         errorCause = errorCause.getCause();
      }

      return cause.toString();
   }
}
