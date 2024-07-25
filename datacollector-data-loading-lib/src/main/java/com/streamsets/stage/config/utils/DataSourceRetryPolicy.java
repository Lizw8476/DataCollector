package com.streamsets.stage.config.utils;

import com.streamsets.pipeline.api.Stage;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DataSourceRetryPolicy {
   private static final Logger LOG = LoggerFactory.getLogger(DataSourceRetryPolicy.class);
   private static final String DATA_SOURCE_EVENT_NAME = "DataSource Operator";
   private final Stage.Context context;
   private final RecoverableDataSource dataSource;
   private final Retry retry;

   public DataSourceRetryPolicy(Stage.Context context, RecoverableDataSource dataSource, int retries, long retryIntervalInSec) {
      this.context = context;
      this.dataSource = dataSource;
      RetryConfig retryConfig = RetryConfig.custom().maxAttempts(retries).waitDuration(Duration.of(retryIntervalInSec, ChronoUnit.SECONDS)).failAfterMaxAttempts(true).retryOnException(this::retryOnException).build();
      this.retry = RetryRegistry.of(retryConfig).retry("DataSource Operator");
      this.configureEventPublisher(this.retry);
   }

   private boolean retryOnException(Throwable throwable) {
      try {
         LOG.error("Restarting SQL DataSource. Reason: ", throwable);
         this.dataSource.restartPool();
      } catch (Exception var3) {
         LOG.error("Failed to restart SQL DataSource: ", var3);
      }

      return !this.context.isPreview() && !this.context.isStopped();
   }

   private void configureEventPublisher(Retry retry) {
      Retry.EventPublisher eventPublisher = retry.getEventPublisher();
      eventPublisher.onRetry((event) -> {
         LOG.warn(String.format("Retry '%s', waiting '%s ms' until attempt '%d'. Last attempt failed with exception '%s'.", event.getName(), event.getWaitInterval().toMillis(), event.getNumberOfRetryAttempts(), event.getLastThrowable()));
      });
      eventPublisher.onError((event) -> {
         LOG.error(String.format("Retry '%s' recorded a failed retry attempt. Number of retry attempts: '%d'. Giving up. Last exception was: '%s'.", event.getName(), event.getNumberOfRetryAttempts(), event.getLastThrowable()));
      });
      eventPublisher.onSuccess((event) -> {
         LOG.info(String.format("Retry '%s' recorded a successful retry attempt. Number of retry attempts: '%d', Last exception was: '%s'.", event.getName(), event.getNumberOfRetryAttempts(), event.getLastThrowable()));
      });
   }

   public Retry getRetry() {
      return this.retry;
   }
}
