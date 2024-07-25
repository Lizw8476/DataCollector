package com.streamsets.pipeline.stage.webclient.common.condition;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientException;

public class DataCollectorErrorResolver {
   public static StageException getStageException(Throwable throwable) {
      StageException exception = null;
      if (throwable instanceof StageException) {
         exception = throwableToStageException(throwable);
      } else if (throwable instanceof WebClientException) {
         exception = stageErrorToStageException(throwable);
      } else if (throwable.getCause() != null) {
         if (throwable.getCause() instanceof StageException) {
            exception = throwableToStageException(throwable.getCause());
         } else if (throwable.getCause() instanceof WebClientException) {
            exception = stageErrorToStageException(throwable.getCause());
         }
      }

      return exception;
   }

   public static StageException getStageException(Throwable throwable, StageException stageException) {
      StageException causeEx = getStageException(throwable);
      return null != causeEx ? causeEx : stageException;
   }

   private static StageException throwableToStageException(Throwable throwable) {
      return (StageException)throwable;
   }

   private static StageException stageErrorToStageException(Throwable throwable) {
      return new StageException(((WebClientException)throwable).getErrorCode(), ((WebClientException)throwable).getParameters());
   }

   public static String getExceptionMessage(Throwable throwable) {
      return throwable.getMessage() == null ? throwable.getClass().getSimpleName() : throwable.getMessage();
   }
}
