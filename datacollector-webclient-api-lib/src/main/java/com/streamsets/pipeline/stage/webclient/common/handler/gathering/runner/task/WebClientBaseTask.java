package com.streamsets.pipeline.stage.webclient.common.handler.gathering.runner.task;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.webclient.common.condition.DataCollectorErrorResolver;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.condition.event.WebClientEventType;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.bean.StatusRecord;
import com.streamsets.pipeline.stage.webclient.common.constant.RuntimeConstants;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.domain.HttpStatusValues;
import com.streamsets.pipeline.stage.webclient.common.domain.PaginationMode;
import com.streamsets.pipeline.stage.webclient.common.domain.PaginationModeValues;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.contract.WebClientTask;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.task.WebClientTaskOutcome;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.task.WebClientTaskSpecification;
import com.streamsets.pipeline.stage.webclient.common.model.WebClientStageSource;
import java.io.IOException;
import java.lang.invoke.SerializedLambda;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class WebClientBaseTask implements WebClientTask {
   private static final Logger logger = LoggerFactory.getLogger(WebClientBaseTask.class);
   private final WebClientRealm realm;
   private final WebClientTaskSpecification specification;
   private WebClientTaskOutcome outcome;

   public WebClientBaseTask(WebClientRealm realm, WebClientTaskSpecification specification) {
      this.realm = realm;
      this.specification = specification;
   }

   public WebClientRealm getRealm() {
      return this.realm;
   }

   public WebClientTaskSpecification getSpecification() {
      return this.specification;
   }

   public WebClientTaskOutcome getOutcome() {
      return this.outcome;
   }

   public void setOutcome(WebClientTaskOutcome outcome) {
      this.outcome = outcome;
   }

   public void hasMoreData() {
      boolean more = true;
      if (!this.getRealm().getSource().equals(WebClientStageSource.Origin) && this.getRealm().getConfiguration().response().paginationMode().equals(PaginationModeValues.None)) {
         more = false;
      }

      if (this.getRealm().getSource().equals(WebClientStageSource.Origin) && this.getRealm().getPaginatorProvider().get(this.getSpecification().getInputRecord()).isStopped()) {
         more = false;
      }

      if (this.getRealm().getSource().equals(WebClientStageSource.Processor) && this.getSpecification().getInputRecord().isPresent() && this.getRealm().getPaginatorProvider().get(this.getSpecification().getInputRecord()).isStopped()) {
         more = false;
      }

      this.getOutcome().setMore(more);
   }

   public WebClientTask get() {
      try {
         this.getAgent().retry(this::apply);
      } catch (InterruptedException var2) {
         Thread.currentThread().interrupt();
      } catch (Throwable var3) {
         throw DataCollectorErrorResolver.getStageException(var3, new StageException(WebClientError.WEB_CLIENT_RUNTIME_0041, new Object[]{var3.toString()}));
      }

      return this;
   }

   public WebClientTask apply() throws IOException {
      try {
         this.getAgent().context().reset();
         this.protocol();
         this.outcome();
         this.hasMoreData();
         this.getAgent().resultRetryState((WebClientTask)this);
         this.processResponse();
      } catch (Throwable var5) {
         this.getAgent().exceptionRetryState(var5);
         throw var5;
      } finally {
         this.processEvent();
      }

      return this;
   }

   public void processResponse() {
      switch (this.getAgent().context().getStatusRetryAnswer()) {
         case Unnecessary:
         case Exhausted:
            switch (((StatusRecord)this.getAgent().context().getState().getStatusRecord().get()).getReactionType()) {
               case Shutdown:
                  Thread.currentThread().interrupt();
               case Success:
                  this.processRecord();
               case Failure:
                  switch (((StatusRecord)this.getAgent().context().getState().getStatusRecord().get()).getReactionHandling()) {
                     case Default:
                     case Abort:
                     default:
                        break;
                     case Record:
                        this.processRecord();
                     case Error:
                        this.processError();
                  }
               case Error:
            }
         case Necessary:
         default:
      }
   }

   public void processRecord() {
      switch (this.getRealm().getQuest().getBatchWriteMode()) {
         case Immediate:
            this.getRealm().getRecordCrafter().craft(this.getOutcome().getData(), this.getOutcome().getHeaders());
            this.getRealm().getPaginatorProvider().get(RuntimeConstants.BASE_RECORD).paginateLinkInHeaders(this.getOutcome().getHeaders());
         case Delayed:
         case Deferred:
            return;
         default:
            throw new StageException(WebClientError.WEB_CLIENT_LINK_0004, new Object[]{this.getRealm().getQuest().getBatchWriteMode()});
      }
   }

   public void processError() {
   }

   public void processException() {
      switch (this.getAgent().context().getTimeoutRetryAnswer()) {
         case Unnecessary:
         case Exhausted:
            switch (((StatusRecord)this.getAgent().context().getState().getStatusRecord().get()).getReactionType()) {
               case Shutdown:
                  Thread.currentThread().interrupt();
               case Timeout:
                  switch (((StatusRecord)this.getAgent().context().getState().getStatusRecord().get()).getReactionHandling()) {
                     case Default:
                     case Abort:
                     default:
                        break;
                     case Record:
                        this.processRecord();
                     case Error:
                        this.processError();
                  }
               case Exception:
                  this.processRecord();
            }
         case Necessary:
         default:
      }
   }

   public void processEvent() {
      if (this.getAgent() == null) {
         throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0030, new Object[0]);
      } else {
         Optional statusRecord = this.getAgent().context().getState().getStatusRecord();
         Optional timeoutRecord = this.getAgent().context().getState().getTimeoutRecord();
         if (this.getRealm().getConfiguration().response().paginationMode().getMode() == PaginationMode.NONE && statusRecord.isPresent() && HttpStatusValues.HTTP_200 == ((StatusRecord)statusRecord.get()).getStatusType()) {
            this.getRealm().getBatchOrchestrator().publishEvent(this.getRealm().getEventPublisher().composeEvent(this.composeResponseEvent(), WebClientEventType.NO_MORE_DATA));
         } else if (statusRecord.isPresent()) {
            this.getRealm().getBatchOrchestrator().publishEvent(this.getRealm().getEventPublisher().composeEvent(this.composeResponseEvent(), WebClientEventType.HTTP_REQUEST));
         } else if (timeoutRecord.isPresent()) {
            this.getRealm().getBatchOrchestrator().publishEvent(this.getRealm().getEventPublisher().composeEvent(this.composeExceptionEvent(), WebClientEventType.HTTP_REQUEST));
         }

      }
   }

   public void cut() {
      this.getRealm().getBatchOrchestrator().writeBatch(null);
   }

   public void close() throws Exception {
      try {
         if (this.outcome != null) {
            this.outcome.close();
         }
      } catch (Throwable var2) {
         logger.trace("Unexpected error closing outcome", var2);
      }

   }

   // $FF: synthetic method
   private static Object $deserializeLambda$(SerializedLambda lambda) {
      switch (lambda.getImplMethodName()) {
         case "apply":
            if (lambda.getImplMethodKind() == 5 && lambda.getFunctionalInterfaceClass().equals("io/vavr/CheckedFunction0") && lambda.getFunctionalInterfaceMethodName().equals("apply") && lambda.getFunctionalInterfaceMethodSignature().equals("()Ljava/lang/Object;") && lambda.getImplClass().equals("com/streamsets/pipeline/stage/webclient/common/handler/gathering/runner/task/WebClientBaseTask") && lambda.getImplMethodSignature().equals("()Lcom/streamsets/pipeline/stage/webclient/common/handler/gathering/contract/WebClientTask;")) {
               return (WebClientBaseTask)lambda.getCapturedArg(0)::apply;
            }
         default:
            throw new IllegalArgumentException("Invalid lambda deserialization");
      }
   }
}
