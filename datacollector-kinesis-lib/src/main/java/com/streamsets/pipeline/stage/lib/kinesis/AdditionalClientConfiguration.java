package com.streamsets.pipeline.stage.lib.kinesis;

import java.util.Arrays;

public enum AdditionalClientConfiguration {
   FAIL_OVER_TIME_MILLIS("failOverTimeMillis"),
   TASK_BACKOFF_TIME_MILLIS("taskBackoffTimeMillis"),
   METRICS_BUFFER_TIME_MILLIS("metricsBufferTimeMillis"),
   METRICS_MAX_QUEUE_SIZE("metricsMaxQueueSize"),
   VALIDATE_SEQUENCE_NUMBER_BEFORE_CHECK_POINTING("validateSequenceNumberBeforeCheckpointing"),
   SHUTDOWN_GRACE_MILLIS("shutdownGraceMillis"),
   BILLING_MODE("billingMode"),
   TIME_OUT_IN_SECONDS("timeoutInSeconds"),
   RETRY_GET_RECORDS_IN_SECONDS("retryGetRecordsInSeconds"),
   MAX_GET_RECORDS_THREAD_POOL("maxGetRecordsThreadPool"),
   MAX_LEASE_RENEWAL_THREADS("maxLeaseRenewalThreads"),
   LOG_WARNING_FOR_TASK_AFTER_MILLIS("logWarningForTaskAfterMillis"),
   LIST_SHARDS_BACK_OFF_TIME_IN_MILLIS("listShardsBackoffTimeInMillis"),
   MAX_LIST_SHARDS_RETRY_ATTEMPTS("maxListShardsRetryAttempts"),
   CLEAN_UP_LEASES_UPON_SHARD_COMPLETION("cleanupLeasesUponShardCompletion"),
   USER_AGENT_PREFIX("userAgentPrefix"),
   USER_AGENT_SUFFIX("userAgentSuffix"),
   MAX_CONNECTIONS("maxConnections"),
   REQUEST_TIMEOUT("requestTimeout"),
   CLIENT_EXECUTION_TIMEOUT("clientExecutionTimeout"),
   THROTTLE_RETRIES("throttleRetries"),
   CONNECTION_MAX_IDLE_MILLIS("connectionMaxIdleMillis"),
   VALIDATE_AFTER_INACTIVITY_MILLIS("validateAfterInactivityMillis"),
   USE_EXPECT_CONTINUE("useExpectContinue"),
   MAX_CONSECUTIVE_RETRIES_BEFORE_THROTTLING("maxConsecutiveRetriesBeforeThrottling"),
   RETRY_MODE("retryMode");

   private final String property;

   private AdditionalClientConfiguration(String property) {
      this.property = property;
   }

   public String getProperty() {
      return this.property;
   }

   public static boolean propertyExists(String property) {
      return Arrays.stream(values()).anyMatch((value) -> {
         return value.getProperty().equalsIgnoreCase(property);
      });
   }

   public static AdditionalClientConfiguration getName(String property) {
      AdditionalClientConfiguration[] var1 = values();
      int var2 = var1.length;

      for(int var3 = 0; var3 < var2; ++var3) {
         AdditionalClientConfiguration e = var1[var3];
         if (e.getProperty().equalsIgnoreCase(property)) {
            return e;
         }
      }

      return null;
   }

   // $FF: synthetic method
   private static AdditionalClientConfiguration[] $values() {
      return new AdditionalClientConfiguration[]{FAIL_OVER_TIME_MILLIS, TASK_BACKOFF_TIME_MILLIS, METRICS_BUFFER_TIME_MILLIS, METRICS_MAX_QUEUE_SIZE, VALIDATE_SEQUENCE_NUMBER_BEFORE_CHECK_POINTING, SHUTDOWN_GRACE_MILLIS, BILLING_MODE, TIME_OUT_IN_SECONDS, RETRY_GET_RECORDS_IN_SECONDS, MAX_GET_RECORDS_THREAD_POOL, MAX_LEASE_RENEWAL_THREADS, LOG_WARNING_FOR_TASK_AFTER_MILLIS, LIST_SHARDS_BACK_OFF_TIME_IN_MILLIS, MAX_LIST_SHARDS_RETRY_ATTEMPTS, CLEAN_UP_LEASES_UPON_SHARD_COMPLETION, USER_AGENT_PREFIX, USER_AGENT_SUFFIX, MAX_CONNECTIONS, REQUEST_TIMEOUT, CLIENT_EXECUTION_TIMEOUT, THROTTLE_RETRIES, CONNECTION_MAX_IDLE_MILLIS, VALIDATE_AFTER_INACTIVITY_MILLIS, USE_EXPECT_CONTINUE, MAX_CONSECUTIVE_RETRIES_BEFORE_THROTTLING, RETRY_MODE};
   }
}
