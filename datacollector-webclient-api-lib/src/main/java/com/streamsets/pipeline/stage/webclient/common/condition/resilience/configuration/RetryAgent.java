package com.streamsets.pipeline.stage.webclient.common.condition.resilience.configuration;

import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import io.github.resilience4j.core.IntervalFunction;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import io.vavr.CheckedFunction0;
import io.vavr.control.Either;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.function.Function;

public interface RetryAgent {
   default RetryContext context(WebClientRealm realm) {
      return new RetryContext(realm);
   }

   RetryContext context();

   default Object retry(RetryConfig configurationTemplate, CheckedFunction0 action) throws Throwable {
      RetryConfig.Builder builder = RetryConfig.from(configurationTemplate);
      int maximumAttempts = this.maximumAttempts();
      if (maximumAttempts != Integer.MIN_VALUE) {
         builder.maxAttempts(maximumAttempts);
      }

      long waitDuration = this.waitDuration();
      if (waitDuration != -2147483648L) {
         builder.waitDuration(Duration.of(waitDuration, ChronoUnit.MILLIS));
      }

      builder.intervalFunction(null).intervalBiFunction(this::waitDurationCalculator).failAfterMaxAttempts(true).retryOnResult((result) -> {
         return this.retryOnResult(this::resultRetryCondition, result);
      }).retryOnException((exception) -> {
         return this.retryOnException(this::exceptionRetryCondition, exception);
      });
      RetryConfig configuration = builder.build();
      return RetryRegistry.of(configuration).retry(UUID.randomUUID().toString()).executeCheckedSupplier(action);
   }

   default boolean retryOnResult(Function condition, Object result) {
      return this.context().getRealm().isActive() && this.context().getRealm().isProducing() && (Boolean)condition.apply(result);
   }

   default boolean retryOnException(Function condition, Throwable exception) {
      return this.context().getRealm().isActive() && this.context().getRealm().isProducing() && (Boolean)condition.apply(exception);
   }

   Object retry(CheckedFunction0 var1) throws Throwable;

   int maximumAttempts();

   long waitDuration();

   void resultRetryState(Object var1);

   Boolean resultRetryCondition(Object var1);

   void exceptionRetryState(Throwable var1);

   Boolean exceptionRetryCondition(Throwable var1);

   Long waitDurationCalculator(Integer var1, Either var2);
}
