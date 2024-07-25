package com.streamsets.pipeline.stage.webclient.common.handler.gathering.runner.work;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.webclient.common.condition.DataCollectorErrorResolver;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.contract.WebClientPlan;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.contract.WebClientWork;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.plan.WebClientPlanSpecification;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.work.WebClientWorkOutcome;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.work.WebClientWorkSpecification;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WebClientTwoStepWork extends WebClientBaseWork {
   private static final Logger logger = LoggerFactory.getLogger(WebClientTwoStepWork.class);
   private WebClientPlan requestPlan;
   private WebClientPlan responsePlan;

   public WebClientTwoStepWork(WebClientRealm realm, WebClientWorkSpecification specification) {
      super(realm, specification);
      this.make();
   }

   private void make() {
      WebClientPlanSpecification requestSpecification = (new WebClientPlanSpecification.WebClientPlanSpecificationBuilder()).withEndpoint(this.getRealm().getConfiguration().connection().requestEndpoint()).withRecord(this.getSpecification().getRecord()).build();
      this.requestPlan = this.getRealm().getAdapter().plan(this.getRealm(), requestSpecification);
      WebClientPlanSpecification responseSpecification = (new WebClientPlanSpecification.WebClientPlanSpecificationBuilder()).withEndpoint(this.getRealm().getConfiguration().connection().responseEndpoint()).withRecord(this.getSpecification().getRecord()).build();
      this.responsePlan = this.getRealm().getAdapter().plan(this.getRealm(), responseSpecification);
   }

   public WebClientWork get() {
      this.setOutcome(new WebClientWorkOutcome());
      CompletableFuture responseFuture = CompletableFuture.supplyAsync(this.requestPlan, this.getRealm().getPlanGatheringHandler());
      WebClientPlan replyPlan = null;

      try {
         while(replyPlan == null && this.getRealm().isActive() && !Thread.currentThread().isInterrupted()) {
            try {
               replyPlan = (WebClientPlan)responseFuture.get(this.getRealm().getBatchOrchestrator().alarm().probe(), TimeUnit.MILLISECONDS);
            } catch (ExecutionException var5) {
               throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0016, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var5), var5});
            } catch (InterruptedException var6) {
               Thread.currentThread().interrupt();
               throw new InterruptedException();
            } catch (TimeoutException var7) {
            }
         }
      } catch (StageException var15) {
         throw var15;
      } catch (InterruptedException var16) {
         Thread.currentThread().interrupt();
      } catch (Exception var17) {
         throw DataCollectorErrorResolver.getStageException(var17, new StageException(WebClientError.WEB_CLIENT_RUNTIME_0020, new Object[]{Thread.currentThread().getName(), var17.toString(), var17}));
      } catch (Throwable var18) {
         throw DataCollectorErrorResolver.getStageException(var18, new StageException(WebClientError.WEB_CLIENT_RUNTIME_0021, new Object[]{Thread.currentThread().getName(), var18.toString(), var18}));
      }

      responseFuture = CompletableFuture.supplyAsync(this.responsePlan, this.getRealm().getPlanGatheringHandler());
      replyPlan = null;

      try {
         while(replyPlan == null && this.getRealm().isActive() && !Thread.currentThread().isInterrupted()) {
            try {
               replyPlan = (WebClientPlan)responseFuture.get(this.getRealm().getBatchOrchestrator().alarm().probe(), TimeUnit.MILLISECONDS);
            } catch (TimeoutException var8) {
            } catch (InterruptedException var9) {
               Thread.currentThread().interrupt();
               throw new InterruptedException();
            } catch (ExecutionException var10) {
               StageException stageException = DataCollectorErrorResolver.getStageException(var10);
               if (stageException != null) {
                  throw stageException;
               }

               throw new StageException(WebClientError.WEB_CLIENT_RUNTIME_0017, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var10), var10});
            }
         }
      } catch (StageException var11) {
         throw var11;
      } catch (InterruptedException var12) {
         Thread.currentThread().interrupt();
      } catch (Exception var13) {
         throw DataCollectorErrorResolver.getStageException(var13, new StageException(WebClientError.WEB_CLIENT_RUNTIME_0022, new Object[]{Thread.currentThread().getName(), var13.toString(), var13}));
      } catch (Throwable var14) {
         throw DataCollectorErrorResolver.getStageException(var14, new StageException(WebClientError.WEB_CLIENT_RUNTIME_0023, new Object[]{Thread.currentThread().getName(), var14.toString(), var14}));
      }

      this.getOutcome().setHeaders(this.responsePlan.getOutcome().getHeaders());
      this.getOutcome().setData(this.responsePlan.getOutcome().getData());
      return this;
   }

   public void close() throws Exception {
      try {
         this.responsePlan.close();
      } catch (Exception var3) {
         logger.warn("Unable to close response plan: {}", this.responsePlan, var3);
      }

      try {
         this.requestPlan.close();
      } catch (Exception var2) {
         logger.warn("Unable to close request plan: {}", this.requestPlan, var2);
      }

   }
}
