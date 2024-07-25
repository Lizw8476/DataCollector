package com.streamsets.pipeline.stage.webclient.common.condition.resilience.agent;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.bean.StatusRecord;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.bean.TaskState;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.bean.TimeoutRecord;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.configuration.RetryAgent;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.context.TaskRetryContext;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.monitor.StatusRetry;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.monitor.TimeoutRetry;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.domain.HttpStatusGroupValues;
import com.streamsets.pipeline.stage.webclient.common.domain.HttpStatusValues;
import com.streamsets.pipeline.stage.webclient.common.domain.TimeoutTypeValues;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.contract.WebClientTask;
import com.streamsets.pipeline.stage.webclient.common.model.ReactionHandling;
import com.streamsets.pipeline.stage.webclient.common.model.RetryAnswer;
import com.streamsets.pipeline.stage.webclient.common.model.WebClientReactionType;
import io.github.resilience4j.retry.RetryConfig;
import io.vavr.CheckedFunction0;
import io.vavr.control.Either;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class TaskRetryAgent implements RetryAgent {
   public static final Logger logger = LoggerFactory.getLogger(TaskRetryAgent.class);
   public static final RetryConfig configuration = RetryConfig.custom().build();
   private final Map statusConditions;
   private final Map timeoutConditions;

   public TaskRetryAgent(WebClientRealm realm) {
      this.statusConditions = realm.getRetryRepository().statusConditions();
      this.timeoutConditions = realm.getRetryRepository().timeoutConditions();
   }

   public TaskRetryContext context(WebClientRealm realm) {
      return new TaskRetryContext(realm);
   }

   public abstract TaskRetryContext context();

   public Map statusConditions() {
      return this.statusConditions;
   }

   public Map timeoutConditions() {
      return this.timeoutConditions;
   }

   private TaskState state() {
      return this.context().getState();
   }

   public WebClientTask retry(CheckedFunction0 action) throws Throwable {
      return (WebClientTask)this.retry(configuration, action);
   }

   public int maximumAttempts() {
      return Integer.MAX_VALUE;
   }

   public long waitDuration() {
      return 2147483647L;
   }

   public Boolean resultRetryCondition(WebClientTask result) {
      return this.context().getStatusRetryAnswer().retry;
   }

   public void resultRetryState(WebClientTask result) {
      RetryAnswer retryAnswer = RetryAnswer.Unnecessary;
      if (result != null) {
         if (result.getOutcome() == null) {
            throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0037, new Object[0]);
         } else {
            HttpStatusValues statusType = this.matchStatus(result.getOutcome().getReaction().getStatus());
            HttpStatusGroupValues statusGroup = HttpStatusGroupValues.group(result.getOutcome().getReaction().getStatus());
            if (statusGroup != HttpStatusGroupValues.Default && statusGroup != HttpStatusGroupValues.UnknownError && statusGroup != HttpStatusGroupValues.WrongError) {
               StatusRetry statusRetry = null;
               if (this.context().contains(statusType)) {
                  statusRetry = this.context().get(statusType);
               } else if (statusGroup == HttpStatusGroupValues.Informational && !this.context().getRealm().getConfiguration().response().informationalHandling || statusGroup == HttpStatusGroupValues.Successful && !this.context().getRealm().getConfiguration().response().successfulHandling || statusGroup == HttpStatusGroupValues.Redirection && !this.context().getRealm().getConfiguration().response().redirectionHandling) {
                  statusRetry = this.context().get(statusType);
               } else if (statusGroup == HttpStatusGroupValues.ClientError || statusGroup == HttpStatusGroupValues.ServerError) {
                  statusRetry = this.context().get(statusType);
               }

               if (statusRetry != null && statusRetry.getSetup().getAction().interval() != null) {
                  statusRetry.getState().updateRetries();
                  if (statusRetry.getState().getRetries() <= statusRetry.getSetup().getRetries()) {
                     retryAnswer = RetryAnswer.Necessary;
                  } else {
                     retryAnswer = RetryAnswer.Exhausted;
                  }
               }
            }

            this.state().setStatusRecord(this.recordFromStatus(result.getOutcome().getReaction().getStatus()));
            if (retryAnswer.retry) {
               logger.debug("Retrying Task procedure due to an undesired result: {}", retryAnswer);
            } else {
               logger.trace("No need to retry Task procedure due to an undesired result: {}", retryAnswer);
            }

            this.context().setStatusRetryAnswer(retryAnswer);
         }
      } else {
         throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0038, new Object[0]);
      }
   }

   public Boolean exceptionRetryCondition(Throwable throwable) {
      return this.context().getTimeoutRetryAnswer().retry;
   }

   public void exceptionRetryState(Throwable throwable) {
      RetryAnswer retryAnswer = RetryAnswer.Unnecessary;
      if (throwable != null) {
         TimeoutTypeValues timeoutType = this.matchException(throwable);
         if (timeoutType != TimeoutTypeValues.Unknown) {
            TimeoutRetry timeoutRetry = this.context().get(timeoutType);
            if (timeoutRetry.getSetup().getAction().interval() != null) {
               timeoutRetry.getState().updateRetries();
               if (timeoutRetry.getState().getRetries() <= timeoutRetry.getSetup().getRetries()) {
                  retryAnswer = RetryAnswer.Necessary;
               } else {
                  retryAnswer = RetryAnswer.Exhausted;
               }
            }
         }

         this.state().setTimeoutRecord(this.recordFromException(throwable));
         if (retryAnswer.retry) {
            logger.debug("Retrying Task procedure due to an undesired exception: {}", retryAnswer, throwable);
         } else {
            logger.trace("No need to retry Task procedure due to an undesired exception: {}", retryAnswer, throwable);
         }

         this.context().setTimeoutRetryAnswer(retryAnswer);
      } else {
         throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0039, new Object[0]);
      }
   }

   private StatusRecord recordFromStatus(int status) {
      HttpStatusValues statusType = this.matchStatus(status);
      HttpStatusGroupValues statusGroup = HttpStatusGroupValues.group(status);
      WebClientReactionType reactionType;
      ReactionHandling reactionHandling;
      StageException abortException;
      switch (statusGroup) {
         case Default:
            reactionType = WebClientReactionType.Error;
            reactionHandling = ReactionHandling.Abort;
            abortException = new StageException(WebClientError.WEB_CLIENT_RUNTIME_0032, new Object[]{statusType, statusGroup});
            break;
         case Informational:
            reactionType = WebClientReactionType.Success;
            reactionHandling = this.reactionHandlingFromStatus(statusType, this.context().getRealm().getConfiguration().response().informationalHandling);
            abortException = new StageException(WebClientError.WEB_CLIENT_RUNTIME_0033, new Object[]{status});
            break;
         case Successful:
            reactionType = WebClientReactionType.Success;
            reactionHandling = this.reactionHandlingFromStatus(statusType, this.context().getRealm().getConfiguration().response().successfulHandling);
            abortException = new StageException(WebClientError.WEB_CLIENT_RUNTIME_0033, new Object[]{status});
            break;
         case Redirection:
            reactionType = WebClientReactionType.Success;
            reactionHandling = this.reactionHandlingFromStatus(statusType, this.context().getRealm().getConfiguration().response().redirectionHandling);
            abortException = new StageException(WebClientError.WEB_CLIENT_RUNTIME_0033, new Object[]{status});
            break;
         case ClientError:
         case ServerError:
            reactionType = WebClientReactionType.Failure;
            reactionHandling = this.reactionHandlingFromStatus(statusType, false);
            abortException = new StageException(WebClientError.WEB_CLIENT_RUNTIME_0034, new Object[]{status});
            break;
         case UnknownError:
            reactionType = WebClientReactionType.Failure;
            reactionHandling = ReactionHandling.Abort;
            abortException = new StageException(WebClientError.WEB_CLIENT_RUNTIME_0035, new Object[]{status});
            break;
         case WrongError:
            reactionType = WebClientReactionType.Error;
            reactionHandling = ReactionHandling.Abort;
            abortException = new StageException(WebClientError.WEB_CLIENT_RUNTIME_0036, new Object[]{status});
            break;
         default:
            reactionType = WebClientReactionType.Error;
            reactionHandling = ReactionHandling.Abort;
            abortException = new StageException(WebClientError.WEB_CLIENT_LINK_0005, new Object[]{statusGroup});
      }

      return (new StatusRecord()).setCode(status).setStatusType(statusType).setStatusGroup(statusGroup).setReactionType(reactionType).setReactionHandling(reactionHandling).setAbortException(abortException);
   }

   private ReactionHandling reactionHandlingFromStatus(HttpStatusValues statusType, boolean defaultSuccess) {
      ReactionHandling reactionHandling;
      if (this.statusConditions.containsKey(statusType)) {
         reactionHandling = ((StatusRetry)this.statusConditions.get(statusType)).getSetup().getFailure().getHandling();
      } else if (defaultSuccess) {
         reactionHandling = ReactionHandling.Record;
      } else {
         reactionHandling = ((StatusRetry)this.statusConditions.get(HttpStatusValues.Default)).getSetup().getFailure().getHandling();
      }

      if (reactionHandling == ReactionHandling.Default) {
         reactionHandling = ((StatusRetry)this.statusConditions.get(HttpStatusValues.Default)).getSetup().getFailure().getHandling();
      }

      return reactionHandling;
   }

   private TimeoutRecord recordFromException(Throwable throwable) {
      TimeoutTypeValues timeoutType = this.matchException(throwable);
      WebClientReactionType reactionType;
      ReactionHandling reactionHandling;
      Throwable abortException;
      if (timeoutType == TimeoutTypeValues.Others) {
         reactionType = WebClientReactionType.Exception;
         reactionHandling = ReactionHandling.Abort;
         abortException = throwable;
      } else if (this.timeoutConditions.containsKey(timeoutType)) {
         reactionType = WebClientReactionType.Timeout;
         reactionHandling = ((TimeoutRetry)this.timeoutConditions.get(timeoutType)).getSetup().getFailure().getHandling();
         abortException = (Throwable)timeoutType.getException().apply(throwable);
      } else {
         reactionType = WebClientReactionType.Timeout;
         reactionHandling = ((TimeoutRetry)this.timeoutConditions.get(TimeoutTypeValues.Default)).getSetup().getFailure().getHandling();
         abortException = (Throwable)timeoutType.getException().apply(throwable);
      }

      if (reactionHandling == ReactionHandling.Default) {
         reactionHandling = ((TimeoutRetry)this.timeoutConditions.get(TimeoutTypeValues.Default)).getSetup().getFailure().getHandling();
      }

      return (new TimeoutRecord()).setThrowable(throwable).setTimeoutType(this.matchException(throwable)).setReactionType(reactionType).setReactionHandling(reactionHandling).setAbortException(abortException);
   }

   public Long waitDurationCalculator(Integer attempt, Either outcome) {
      if (this.state().getStatusRecord().isPresent()) {
         StatusRetry retry = this.context().get(((StatusRecord)this.state().getStatusRecord().get()).getStatusType());
         return retry.getState().updateWait((Long)retry.getSetup().getAction().interval().apply(retry));
      } else if (this.state().getTimeoutRecord().isPresent()) {
         TimeoutRetry retry = this.context().get(((TimeoutRecord)this.state().getTimeoutRecord().get()).getTimeoutType());
         return retry.getState().updateWait((Long)retry.getSetup().getAction().interval().apply(retry));
      } else {
         throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0040, new Object[0]);
      }
   }

   private HttpStatusValues matchStatus(int status) {
      this.context().getState().clear();
      return this.context().getRealm().getAdapter().statusMatcher().match(status);
   }

   private TimeoutTypeValues matchException(Throwable throwable) {
      this.context().getState().clear();
      return this.context().getRealm().getAdapter().exceptionMatcher().match(throwable);
   }

   public String situation() {
      StringBuilder situation = new StringBuilder();
      AtomicBoolean first = new AtomicBoolean(true);
      this.statusConditions.entrySet().forEach((statusCondition) -> {
         situation.append(first.get() ? "" : " & ").append(((HttpStatusValues)statusCondition.getKey()).getCode()).append(": ").append("Retries").append("= ").append(((StatusRetry)statusCondition.getValue()).getState().getRetries()).append(" - ").append("Wait").append("= ").append(((StatusRetry)statusCondition.getValue()).getState().getWait());
         first.set(false);
      });
      this.timeoutConditions.entrySet().forEach((timeCondition) -> {
         situation.append(first.get() ? "" : " & ").append(((TimeoutTypeValues)timeCondition.getKey()).name()).append(": ").append("Retries").append("= ").append(((TimeoutRetry)timeCondition.getValue()).getState().getRetries()).append(" - ").append("Wait").append("= ").append(((TimeoutRetry)timeCondition.getValue()).getState().getWait());
         first.set(false);
      });
      return situation.toString();
   }
}
