package com.streamsets.pipeline.stage.webclient.common.condition.resilience.agent;

import com.streamsets.pipeline.stage.webclient.common.condition.resilience.configuration.RetryAgent;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.configuration.RetryContext;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.contract.WebClientQuest;
import io.github.resilience4j.retry.RetryConfig;
import io.vavr.CheckedFunction0;
import io.vavr.control.Either;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class QuestRetryAgent implements RetryAgent {
   public static final Logger logger = LoggerFactory.getLogger(QuestRetryAgent.class);
   public static final RetryConfig configuration = RetryConfig.custom().build();
   private final RetryContext context;

   public QuestRetryAgent(WebClientRealm realm) {
      this.context = this.context(realm);
   }

   public RetryContext context() {
      return this.context;
   }

   public WebClientQuest retry(CheckedFunction0 action) throws Throwable {
      return (WebClientQuest)this.retry(configuration, action);
   }

   public int maximumAttempts() {
      return Integer.MAX_VALUE;
   }

   public long waitDuration() {
      return 2147483647L;
   }

   public void resultRetryState(WebClientQuest contextstageWebClientQuest) {
   }

   public Boolean resultRetryCondition(WebClientQuest contextstageWebClientQuest) {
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
