package com.streamsets.pipeline.stage.webclient.common.condition.resilience.configuration;

import com.streamsets.pipeline.stage.webclient.common.condition.resilience.agent.PlanRetryAgent;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.agent.QuestRetryAgent;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.agent.WorkRetryAgent;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.monitor.StatusRetry;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.monitor.StatusRetrySetup;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.monitor.StatusRetryState;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.monitor.TimeoutRetry;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.monitor.TimeoutRetrySetup;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.monitor.TimeoutRetryState;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.domain.TimeoutTypeValues;
import java.util.HashMap;
import java.util.Map;

public final class RetryRepository {
   public static final long NO_TIMEOUT_SETTING = -1L;
   public static final long NO_TIMEOUT_STANDARD = 0L;
   public static final int NULL_ATTEMPTS = Integer.MIN_VALUE;
   public static final int NEVER_RETRY = 1;
   public static final int NO_LIMIT_RETRY = Integer.MAX_VALUE;
   public static final int NO_ATTEMPT = -1;
   public static final long NULL_DURATION = -2147483648L;
   public static final long NEVER_WAIT = 0L;
   public static final long NO_LIMIT_WAIT = 2147483647L;
   private final Map statusConditionsTemplate = new HashMap();
   private final Map timeoutConditionsTemplate;

   public QuestRetryAgent quest(WebClientRealm realm) {
      return new QuestRetryAgent(realm);
   }

   public WorkRetryAgent work(WebClientRealm realm) {
      return new WorkRetryAgent(realm);
   }

   public PlanRetryAgent plan(WebClientRealm realm) {
      return new PlanRetryAgent(realm);
   }

   public RetryRepository(WebClientRealm realm) {
      this.statusConditionsTemplate(realm);
      this.timeoutConditionsTemplate = new HashMap();
      this.timeoutConditionsTemplate(realm);
   }

   private void statusConditionsTemplate(WebClientRealm realm) {
      realm.getConfiguration().response().statusActions().forEach((action) -> {
         action.codes.forEach((code) -> {
            StatusRetrySetup statusRetrySetup = new StatusRetrySetup(action.action, action.backoff, action.retries, action.failure);
            StatusRetryState statusRetryState = new StatusRetryState();
            StatusRetry statusRetry = new StatusRetry(statusRetrySetup, statusRetryState);
            this.statusConditionsTemplate.put(code, statusRetry);
         });
      });
   }

   public void timeoutConditionsTemplate(WebClientRealm realm) {
      realm.getConfiguration().response().timeoutActions().forEach((action) -> {
         action.types.forEach((type) -> {
            TimeoutRetrySetup timeoutRetrySetup = new TimeoutRetrySetup(action.timeout, action.action, action.backoff, action.retries, action.failure);
            TimeoutRetryState timeoutRetryState = new TimeoutRetryState();
            TimeoutRetry timeoutRetry = new TimeoutRetry(timeoutRetrySetup, timeoutRetryState);
            this.timeoutConditionsTemplate.put(type, timeoutRetry);
         });
      });
   }

   public Map statusConditions() {
      Map statusConditions = new HashMap();
      this.statusConditionsTemplate.forEach((code, retry) -> {
         statusConditions.put(code, new StatusRetry(retry.getSetup(), new StatusRetryState()));
      });
      return statusConditions;
   }

   public Map timeoutConditions() {
      Map timeoutConditions = new HashMap();
      this.timeoutConditionsTemplate.forEach((type, retry) -> {
         timeoutConditions.put(type, new TimeoutRetry(retry.getSetup(), new TimeoutRetryState()));
      });
      return timeoutConditions;
   }

   public long getConnectTimeout() {
      return this.normalizeTimeout((long)((TimeoutRetry)this.timeoutConditionsTemplate.getOrDefault(TimeoutTypeValues.Connect, (TimeoutRetry)this.timeoutConditionsTemplate.get(TimeoutTypeValues.Default))).getSetup().getTimeout());
   }

   public long getRequestTimeout() {
      return this.normalizeTimeout((long)((TimeoutRetry)this.timeoutConditionsTemplate.getOrDefault(TimeoutTypeValues.Request, (TimeoutRetry)this.timeoutConditionsTemplate.get(TimeoutTypeValues.Default))).getSetup().getTimeout());
   }

   public long getResponseTimeout() {
      return this.normalizeTimeout((long)((TimeoutRetry)this.timeoutConditionsTemplate.getOrDefault(TimeoutTypeValues.Response, (TimeoutRetry)this.timeoutConditionsTemplate.get(TimeoutTypeValues.Default))).getSetup().getTimeout());
   }

   public long getInvokeTimeout() {
      return this.normalizeTimeout((long)((TimeoutRetry)this.timeoutConditionsTemplate.getOrDefault(TimeoutTypeValues.Invoke, (TimeoutRetry)this.timeoutConditionsTemplate.get(TimeoutTypeValues.Default))).getSetup().getTimeout());
   }

   private long normalizeTimeout(long timeout) {
      return timeout == -1L ? 0L : timeout;
   }
}
