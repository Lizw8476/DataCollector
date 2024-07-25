package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.domain;

import java.util.concurrent.TimeUnit;

public class OracleCDCConstants {
   public static final String MONITOR_BUFFER_SIZE_KEY = "com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.monitorBufferSize";
   public static final String NO_OFFSET = "{NO_OFFSET}";
   public static final String ROOT_CONTAINER = "cdb$root";
   public static final long STARTED_LOGMINER_SESSION_WARMUP = 5000L;
   public static final long TRANSIENT_REDOLOGS_WAIT_TRIES = 30L;
   public static final long TRANSIENT_REDOLOGS_WAIT_TIME = 2000L;
   public static final String MINIMUM_DISTANCE_FROM_CURRENT_TIME = "1";
   public static final long SAFETY_DISTANCE_TIME_MARGIN = 1L;
   public static final long TO_MILLISECONDS = 1000L;
   private static final int MAX_TOTAL_RECOVERIES = 3;
   private static final int BACKOFF_INTERVAL = 1000;
   private static final int BACKOFF_RAMP_UP = 2;
   private static final int BACKOFF_RETRIES = 9;
   private static final int CONNECTION_VALIDATION_TIMEOUT = 30;
   private static final int CONNECTION_PING_TIMEOUT = 30000;
   public static final String UNKNOWN_COLUMN_TYPE = "UNKNOWN";
   public static final int FUTURE_GET_TIMEOUT = 10;
   public static final TimeUnit FUTURE_GET_TIMEOUT_UNIT;

   public static int getConnectionValidationTimeout() {
      return 30;
   }

   public static int getConnectionPingTimeout() {
      return 30000;
   }

   static {
      FUTURE_GET_TIMEOUT_UNIT = TimeUnit.MINUTES;
   }

   public static enum RetryMode {
      ARITHMETIC,
      GEOMETRIC;

      // $FF: synthetic method
      private static RetryMode[] $values() {
         return new RetryMode[]{ARITHMETIC, GEOMETRIC};
      }
   }

   public static enum RetryPolicy {
      RECOVER_DATABASE_SESSION(OracleCDCConstants.RetryMode.GEOMETRIC, 1000L, 2L, 9L),
      RECOVER_LOGMINER_SESSION(OracleCDCConstants.RetryMode.GEOMETRIC, 1000L, 2L, 9L),
      PRODUCE(OracleCDCConstants.RetryMode.ARITHMETIC, 5000L, 5000L, 2L),
      START_GENERATOR_THREAD(OracleCDCConstants.RetryMode.GEOMETRIC, 1000L, 2L, 5L),
      START_LOGMINER_SESSION(OracleCDCConstants.RetryMode.GEOMETRIC, 1000L, 2L, 5L);

      private final RetryMode retryMode;
      private final long backoffSeed;
      private final long backoffRampUp;
      private final long backoffRetries;

      private RetryPolicy(RetryMode retryMode, long backoffSeed, long backoffRampUp, long backoffRetries) {
         this.retryMode = retryMode;
         this.backoffSeed = backoffSeed;
         this.backoffRampUp = backoffRampUp;
         this.backoffRetries = backoffRetries;
      }

      public long time(long iteration) {
         if (this.retryMode == OracleCDCConstants.RetryMode.ARITHMETIC) {
            return this.backoffSeed + this.backoffRampUp * (iteration - 1L);
         } else {
            return this.retryMode == OracleCDCConstants.RetryMode.GEOMETRIC ? (long)((double)this.backoffSeed * Math.pow((double)this.backoffRampUp, (double)(iteration - 1L))) : -1L;
         }
      }

      public RetryMode getRetryMode() {
         return this.retryMode;
      }

      public long getBackoffSeed() {
         return this.backoffSeed;
      }

      public long getBackoffRampUp() {
         return this.backoffRampUp;
      }

      public long getBackoffRetries() {
         return this.backoffRetries;
      }

      // $FF: synthetic method
      private static RetryPolicy[] $values() {
         return new RetryPolicy[]{RECOVER_DATABASE_SESSION, RECOVER_LOGMINER_SESSION, PRODUCE, START_GENERATOR_THREAD, START_LOGMINER_SESSION};
      }
   }
}
