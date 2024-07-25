package com.streamsets.pipeline.stage.cloudstorage.lib.resilience;

import com.google.cloud.storage.StorageException;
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
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class GCSRetryPolicy {
   private static final Logger LOG = LoggerFactory.getLogger(GCSRetryPolicy.class);
   private String eventName;
   private Retry retry;
   private RetryConfig retryConfig;
   private Retry.EventPublisher eventPublisher;

   public GCSRetryPolicy(String eventName, int numberOfRetries, int retryInterval) {
      this.eventName = eventName != null ? eventName : UUID.randomUUID().toString();
      this.retryConfig = this.buildRetryConfig(numberOfRetries, retryInterval);
      this.init(this.retryConfig);
   }

   public void init(RetryConfig retryConfig) {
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

   public RetryConfig buildRetryConfig(int numberOfRetries, int retryInterval) {
      return RetryConfig.custom().maxAttempts(numberOfRetries).waitDuration(Duration.of((long)retryInterval, ChronoUnit.MILLIS)).failAfterMaxAttempts(true).retryExceptions(new Class[]{UnknownHostException.class, SocketException.class, SocketTimeoutException.class}).retryOnException((throwable) -> {
         return this.isRetryNeeded((Throwable) throwable);
      }).ignoreExceptions(new Class[]{OnRecordErrorException.class}).build();
   }

   private boolean isRetryNeeded(Throwable throwable) {
      boolean isRetryNeeded = false;
      if (throwable instanceof StorageException) {
         StorageException storageException = (StorageException)throwable;
         isRetryNeeded = storageException.isRetryable();
         if (!isRetryNeeded) {
            Throwable cause = ExceptionUtils.getRootCause(throwable);
            if (cause instanceof UnknownHostException || cause instanceof SocketException || cause instanceof SocketTimeoutException) {
               isRetryNeeded = true;
            }
         }
      }

      return isRetryNeeded;
   }
}
