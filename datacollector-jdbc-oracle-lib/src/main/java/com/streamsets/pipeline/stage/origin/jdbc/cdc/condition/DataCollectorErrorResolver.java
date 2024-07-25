package com.streamsets.pipeline.stage.origin.jdbc.cdc.condition;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.StageError;
import java.util.Optional;
import oracle.jdbc.OracleDatabaseException;

public class DataCollectorErrorResolver {
   public static StageException getStageException(Throwable throwable) {
      StageException exception = null;
      if (throwable instanceof StageException) {
         exception = throwableToStageException(throwable);
      } else if (throwable instanceof StageError) {
         exception = stageErrorToStageException(throwable);
      } else if (throwable.getCause() != null) {
         if (throwable.getCause() instanceof StageException) {
            exception = throwableToStageException(throwable.getCause());
         } else if (throwable.getCause() instanceof StageError) {
            exception = stageErrorToStageException(throwable.getCause());
         }
      }

      return exception;
   }

   public static Optional getOracleDatabaseException(Throwable throwable) {
      Throwable cause = throwable;

      for(int i = 0; i < 10; ++i) {
         if (cause instanceof OracleDatabaseException) {
            return Optional.ofNullable((OracleDatabaseException)cause);
         }

         if (cause.getCause() == null || cause.getCause() == cause) {
            return Optional.empty();
         }

         cause = cause.getCause();
      }

      if (cause != null && cause instanceof OracleDatabaseException) {
         return Optional.ofNullable((OracleDatabaseException)cause);
      } else {
         return Optional.empty();
      }
   }

   private static StageException throwableToStageException(Throwable throwable) {
      return (StageException)throwable;
   }

   private static StageException stageErrorToStageException(Throwable throwable) {
      return new StageException(((StageError)throwable).getErrorCode(), ((StageError)throwable).getParameters());
   }

   public static String getExceptionMessage(Throwable throwable) {
      return throwable.getMessage() == null ? throwable.getClass().getSimpleName() : throwable.getMessage();
   }
}
