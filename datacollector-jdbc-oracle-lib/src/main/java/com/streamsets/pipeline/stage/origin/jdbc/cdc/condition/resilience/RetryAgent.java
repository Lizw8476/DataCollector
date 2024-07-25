package com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.resilience;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.ResilienceStatus;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import io.vavr.CheckedFunction0;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.function.Function;

public interface RetryAgent {
   Object retry(OracleCDCOriginRealm var1, CheckedFunction0 var2) throws Throwable;

   default Object retry(OracleCDCOriginRealm realm, RetryConfig configurationTemplate, int maxAttempts, int waitDuration, Function resultCondition, Function exceptionCondition, CheckedFunction0 supplier, ResilienceStatus status) throws Throwable {
      RetryConfig configuration = RetryConfig.from(configurationTemplate).maxAttempts(maxAttempts).waitDuration(Duration.of((long)waitDuration, ChronoUnit.MILLIS)).failAfterMaxAttempts(true).retryOnResult((response) -> {
         boolean retry = false;
         if (realm.isActive() && (Boolean)resultCondition.apply(response)) {
            retry = true;
         }

         this.reportStatus(realm, retry, status);
         return retry;
      }).retryOnException((throwable) -> {
         boolean retry = false;
         if (realm.isActive() && (Boolean)exceptionCondition.apply(throwable)) {
            retry = true;
         }

         this.reportStatus(realm, retry, status);
         return retry;
      }).build();
      return RetryRegistry.of(configuration).retry(UUID.randomUUID().toString()).executeCheckedSupplier(supplier);
   }

   default void reportStatus(OracleCDCOriginRealm realm, boolean retry, ResilienceStatus status) {
      if (retry) {
         if (realm.getMeasures().getResilienceStatus().get() != status) {
            realm.getMeasures().getResilienceStatus().set(status);
            realm.getMeasures().getResilienceStart().set(LocalDateTime.now());
         }
      } else if (realm.getMeasures().getResilienceStatus().get() != ResilienceStatus.HEALTHY) {
         realm.getMeasures().getResilienceStatus().set(ResilienceStatus.HEALTHY);
         realm.getMeasures().getResilienceStart().set(LocalDateTime.now());
      }

   }
}
