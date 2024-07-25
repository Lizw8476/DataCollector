package com.streamsets.pipeline.lib.mongodb.atlas.resilience;

import com.mongodb.MongoSocketException;
import com.mongodb.MongoTimeoutException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MongoDBAtlasRetryPolicy {
   private static final Logger LOG = LoggerFactory.getLogger(MongoDBAtlasRetryPolicy.class);
   private Retry retry;
   private RetryConfig retryConfig;
   private String eventName;
   private Retry.EventPublisher eventPublisher;

   public MongoDBAtlasRetryPolicy(String eventName, int numberOfRetries, int retryInterval) {
      this.eventName = eventName != null ? eventName : UUID.randomUUID().toString();
      this.retryConfig = this.buildRetryConfig(numberOfRetries, retryInterval);
      this.init(this.retryConfig);
   }

   private void init(RetryConfig retryConfig) {
      this.retry = RetryRegistry.of(retryConfig).retry(this.eventName);
      this.configureEventPublisher(this.retry);
   }

   private void configureEventPublisher(Retry retry) {
      this.eventPublisher = retry.getEventPublisher();
      this.eventPublisher.onRetry((event) -> {
         LOG.warn(String.format("Retry '%s', waiting '%s ms' until attempt '%d'. Last attempt failed with exception '%s'.", event.getName(), event.getWaitInterval().toMillis(), event.getNumberOfRetryAttempts(), event.getLastThrowable()));
      });
      this.eventPublisher.onError((event) -> {
         LOG.error(String.format("Retry '%s' recorded a failed retry attempt. Number of retry attempts: '%d'. Giving up. Last exception was: '%s'.", event.getName(), event.getNumberOfRetryAttempts(), event.getLastThrowable()));
      });
      this.eventPublisher.onSuccess((event) -> {
         LOG.info(String.format("Retry '%s' recorded a successful retry attempt. Number of retry attempts: '%d', Last exception was: '%s'.", event.getName(), event.getNumberOfRetryAttempts(), event.getLastThrowable()));
      });
   }

   public void retry(Runnable runnable) throws Exception {
      this.retry.executeRunnable(runnable);
   }

   private RetryConfig buildRetryConfig(int numberOfRetries, int retryInterval) {
      return RetryConfig.custom().maxAttempts(numberOfRetries).waitDuration(Duration.of((long)retryInterval, ChronoUnit.MILLIS)).failAfterMaxAttempts(true).retryExceptions(new Class[]{MongoSocketException.class, MongoTimeoutException.class, SocketException.class, SocketTimeoutException.class, UnknownHostException.class}).ignoreExceptions(new Class[]{OnRecordErrorException.class}).build();
   }
}
