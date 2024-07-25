package com.streamsets.pipeline.stage.webclient.common.condition.resilience.agent;

import com.streamsets.pipeline.stage.webclient.common.condition.resilience.configuration.RetryAgent;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.configuration.RetryContext;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.contract.WebClientWork;
import io.github.resilience4j.retry.RetryConfig;
import io.vavr.CheckedFunction0;
import io.vavr.control.Either;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WorkRetryAgent implements RetryAgent {
   public static final Logger logger = LoggerFactory.getLogger(WorkRetryAgent.class);
   public static final RetryConfig configuration = RetryConfig.custom().build();
   private final RetryContext context;

   public WorkRetryAgent(WebClientRealm realm) {
      this.context = this.context(realm);
   }

   public RetryContext context() {
      return this.context;
   }

   public WebClientWork retry(CheckedFunction0 action) throws Throwable {
      return (WebClientWork)this.retry(configuration, action);
   }

   public int maximumAttempts() {
      return Integer.MAX_VALUE;
   }

   public long waitDuration() {
      return 2147483647L;
   }

   public void resultRetryState(WebClientWork contextstageWebClientWork) {
   }

   public Boolean resultRetryCondition(WebClientWork contextstageWebClientWork) {
      return false;
   }

   public void exceptionRetryState(Throwable throwable) {
   }

   public Boolean exceptionRetryCondition(Throwable throwable) {
      return false;
   }

   public Long waitDurationCalculator(Integer attempt, Either outcome) {
      return 0L;
   }
}
