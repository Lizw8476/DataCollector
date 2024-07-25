package com.streamsets.pipeline.stage.webclient.common.condition.resilience.context;

import com.streamsets.pipeline.stage.webclient.common.condition.resilience.bean.TaskState;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.configuration.RetryContext;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.monitor.StatusRetry;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.monitor.StatusRetryState;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.monitor.TimeoutRetry;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.monitor.TimeoutRetryState;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.domain.HttpStatusValues;
import com.streamsets.pipeline.stage.webclient.common.domain.TimeoutTypeValues;
import com.streamsets.pipeline.stage.webclient.common.model.RetryAnswer;
import java.time.LocalDateTime;
import java.util.Map;

public class TaskRetryContext extends RetryContext {
   private final Map statusConditions;
   private final Map timeoutConditions;
   private LocalDateTime requestInstant;
   private RetryAnswer statusRetryAnswer;
   private RetryAnswer timeoutRetryAnswer;
   private final TaskState state;

   public TaskRetryContext(WebClientRealm realm) {
      super(realm);
      this.statusRetryAnswer = RetryAnswer.Unnecessary;
      this.timeoutRetryAnswer = RetryAnswer.Unnecessary;
      this.state = new TaskState();
      this.statusConditions = realm.getRetryRepository().statusConditions();
      this.timeoutConditions = realm.getRetryRepository().timeoutConditions();
   }

   public Map getStatusConditions() {
      return this.statusConditions;
   }

   public Map getTimeoutConditions() {
      return this.timeoutConditions;
   }

   public LocalDateTime getRequestInstant() {
      return this.requestInstant;
   }

   public TaskRetryContext setRequestInstant(LocalDateTime requestInstant) {
      this.requestInstant = requestInstant;
      return this;
   }

   public RetryAnswer getStatusRetryAnswer() {
      return this.statusRetryAnswer;
   }

   public TaskRetryContext setStatusRetryAnswer(RetryAnswer statusRetryAnswer) {
      this.statusRetryAnswer = statusRetryAnswer;
      return this;
   }

   public RetryAnswer getTimeoutRetryAnswer() {
      return this.timeoutRetryAnswer;
   }

   public TaskRetryContext setTimeoutRetryAnswer(RetryAnswer timeoutRetryAnswer) {
      this.timeoutRetryAnswer = timeoutRetryAnswer;
      return this;
   }

   public TaskState getState() {
      return this.state;
   }

   public boolean contains(HttpStatusValues status) {
      return this.statusConditions.containsKey(status);
   }

   public StatusRetry get(HttpStatusValues status) {
      this.statusConditions.putIfAbsent(status, new StatusRetry(((StatusRetry)this.statusConditions.get(HttpStatusValues.Default)).getSetup(), new StatusRetryState()));
      return (StatusRetry)this.statusConditions.get(status);
   }

   public boolean contains(TimeoutTypeValues type) {
      return this.timeoutConditions.containsKey(type);
   }

   public TimeoutRetry get(TimeoutTypeValues type) {
      this.timeoutConditions.putIfAbsent(type, new TimeoutRetry(((TimeoutRetry)this.timeoutConditions.get(TimeoutTypeValues.Default)).getSetup(), new TimeoutRetryState()));
      return (TimeoutRetry)this.timeoutConditions.get(type);
   }

   public void reset() {
      super.reset();
      this.state.clear();
      this.statusRetryAnswer = RetryAnswer.Unnecessary;
      this.timeoutRetryAnswer = RetryAnswer.Unnecessary;
      this.requestInstant = LocalDateTime.now();
   }
}
