package com.streamsets.pipeline.stage.webclient.common.handler.gathering.runner.plan;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.webclient.common.condition.DataCollectorErrorResolver;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.constant.RuntimeConstants;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.contract.WebClientPlan;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.contract.WebClientTask;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.plan.WebClientPlanOutcome;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.plan.WebClientPlanSpecification;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.task.WebClientTaskSpecification;
import com.streamsets.pipeline.stage.webclient.common.pagination.Paginator;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class WebClientBasePlan implements WebClientPlan {
   private static final Logger logger = LoggerFactory.getLogger(WebClientBasePlan.class);
   private final WebClientRealm realm;
   private final WebClientPlanSpecification specification;
   private WebClientPlanOutcome outcome;

   public WebClientBasePlan(WebClientRealm realm, WebClientPlanSpecification specification) {
      this.realm = realm;
      this.specification = specification;
   }

   public WebClientRealm getRealm() {
      return this.realm;
   }

   public WebClientPlanSpecification getSpecification() {
      return this.specification;
   }

   public WebClientPlanOutcome getOutcome() {
      return this.outcome;
   }

   public void setOutcome(WebClientPlanOutcome outcome) {
      this.outcome = outcome;
   }

   public WebClientPlan get() {
      this.setOutcome(new WebClientPlanOutcome());
      Paginator paginator = this.getRealm().getPaginatorProvider().addOrGet(this.getSpecification().getRecord());
      paginator.getStatus().setInputRecord((Record)this.getSpecification().getRecord().orElse(null));

      while(this.getOutcome().hasMore() && this.getRealm().isActive() && !Thread.currentThread().isInterrupted()) {
         try {
            Optional endpoint;
            for(endpoint = this.getRealm().getPaginatorProvider().get(this.getSpecification().getRecord()).getEndpointProvider().get(); endpoint.isEmpty(); endpoint = this.getRealm().getPaginatorProvider().get(this.getSpecification().getRecord()).getEndpointProvider().get()) {
               RuntimeConstants.PAGINATION_INTERVAL_UNIT.sleep(300L);
            }

            paginator.paginatePage(1L);
            WebClientTaskSpecification taskSpecification = (new WebClientTaskSpecification.WebClientTaskSpecificationBuilder()).withEndpoint((String)endpoint.get()).withMethod(this.getRealm().getRequestSpecification().getMethod(this.getSpecification().getRecord())).withBody(this.getRealm().getRequestSpecification().getBody(this.getSpecification().getRecord())).withContentType(this.getRealm().getRequestSpecification().getContentType()).withInputRecord(this.getSpecification().getRecord()).build();
            label152:
            switch (this.getRealm().getQuest().getBatchWriteMode()) {
               case Immediate:
                  break;
               case Deferred:
                  WebClientTask requestTask = this.realm.getAdapter().task(this.realm, taskSpecification);
                  CompletableFuture future = CompletableFuture.supplyAsync(requestTask, this.getRealm().getTaskGatheringHandler());
                  WebClientTask responseTask = null;

                  while(true) {
                     if (responseTask != null || !this.getRealm().isActive() || Thread.currentThread().isInterrupted()) {
                        break label152;
                     }

                     try {
                        responseTask = (WebClientTask)future.get(this.getRealm().getBatchOrchestrator().alarm().remaining(), TimeUnit.MILLISECONDS);
                        WebClientTask replyTask = (WebClientTask)responseTask.get();
                        this.processTaskReply(replyTask, this.getSpecification().getRecord());
                     } catch (ExecutionException var24) {
                        throw DataCollectorErrorResolver.getStageException(var24, new StageException(WebClientError.WEB_CLIENT_RUNTIME_0024, new Object[]{Thread.currentThread().getName(), var24.toString(), var24}));
                     } catch (InterruptedException var25) {
                        Thread.currentThread().interrupt();
                        throw new InterruptedException();
                     } catch (TimeoutException var26) {
                        logger.debug("Sending partial batch with {} records honoring Batch Wait Time", this.getRealm().getBatchOrchestrator().recordCount());
                        this.getRealm().getBatchOrchestrator().disposeBatch(false);
                     } finally {
                        try {
                           requestTask.close();
                        } catch (Throwable var23) {
                           logger.trace("Unexpected error closing task", var23);
                        }

                     }
                  }
               default:
                  throw new StageException(WebClientError.WEB_CLIENT_LINK_0001, new Object[]{this.getRealm().getQuest().getBatchWriteMode()});
            }
         } catch (StageException var28) {
            throw var28;
         } catch (InterruptedException var29) {
            Thread.currentThread().interrupt();
         } catch (Exception var30) {
            throw DataCollectorErrorResolver.getStageException(var30, new StageException(WebClientError.WEB_CLIENT_RUNTIME_0025, new Object[]{var30.toString(), var30}));
         } catch (Throwable var31) {
            throw DataCollectorErrorResolver.getStageException(var31, new StageException(WebClientError.WEB_CLIENT_RUNTIME_0026, new Object[]{var31.toString(), var31}));
         }

         if (this.getRealm().getConfiguration().request().requestWaitTime() > 0) {
            try {
               Thread.sleep((long)this.getRealm().getConfiguration().request().requestWaitTime());
            } catch (InterruptedException var22) {
               Thread.currentThread().interrupt();
            }
         }
      }

      return this;
   }

   private void processTaskReply(WebClientTask replyTask, Optional inputRecord) {
      if (replyTask != null) {
         if (inputRecord.isPresent()) {
            this.getRealm().getRecordCrafter().craft(inputRecord, replyTask.getOutcome().getData(), replyTask.getOutcome().getHeaders());
         } else {
            this.getRealm().getRecordCrafter().craft(replyTask.getOutcome().getData(), replyTask.getOutcome().getHeaders());
         }

         this.getRealm().getPaginatorProvider().get(inputRecord).paginateLinkInHeaders(replyTask.getOutcome().getHeaders());
         this.getOutcome().setData(replyTask.getOutcome().getData());
         this.getOutcome().setHeaders(replyTask.getOutcome().getHeaders());
         this.getOutcome().setMore(replyTask.getOutcome().hasMore());
      }

      if (!this.getOutcome().hasMore()) {
         Paginator paginator = this.getRealm().getPaginatorProvider().get(this.getSpecification().getRecord());
         paginator.getStatus().flush();
         this.getRealm().getPaginatorProvider().remove(this.getSpecification().getRecord());
      }

   }

   public void cut() {
      this.getRealm().getBatchOrchestrator().writeBatch(null);
   }

   public void close() throws Exception {
   }
}
