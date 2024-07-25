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

public class WebClientOneStepWork extends WebClientBaseWork {
   private static final Logger logger = LoggerFactory.getLogger(WebClientOneStepWork.class);
   private WebClientPlan requestPlan;

   public WebClientOneStepWork(WebClientRealm realm, WebClientWorkSpecification specification) {
      super(realm, specification);
      this.make();
   }

   private void make() {
      WebClientPlanSpecification specification = (new WebClientPlanSpecification.WebClientPlanSpecificationBuilder()).withEndpoint("Plan Endpoint").withRecord(this.getSpecification().getRecord()).build();
      this.requestPlan = this.getRealm().getAdapter().plan(this.getRealm(), specification);
   }

   public WebClientWork get() {
      this.setOutcome(new WebClientWorkOutcome());
      CompletableFuture future = CompletableFuture.supplyAsync(this.requestPlan, this.getRealm().getPlanGatheringHandler());
      WebClientPlan replyPlan = null;

      try {
         while(replyPlan == null && this.getRealm().isActive() && !Thread.currentThread().isInterrupted()) {
            try {
               replyPlan = (WebClientPlan)future.get(this.getRealm().getBatchOrchestrator().alarm().probe(), TimeUnit.MILLISECONDS);
               this.getOutcome().setHeaders(replyPlan.getOutcome().getHeaders());
               this.getOutcome().setData(replyPlan.getOutcome().getData());
            } catch (ExecutionException var4) {
               throw DataCollectorErrorResolver.getStageException(var4, new StageException(WebClientError.WEB_CLIENT_RUNTIME_0015, new Object[]{var4.toString(), var4}));
            } catch (InterruptedException var5) {
               Thread.currentThread().interrupt();
               throw new InterruptedException();
            } catch (TimeoutException var6) {
            }
         }
      } catch (StageException var7) {
         throw var7;
      } catch (InterruptedException var8) {
         Thread.currentThread().interrupt();
      } catch (Exception var9) {
         throw DataCollectorErrorResolver.getStageException(var9, new StageException(WebClientError.WEB_CLIENT_RUNTIME_0018, new Object[]{Thread.currentThread().getName(), var9.toString(), var9}));
      } catch (Throwable var10) {
         throw DataCollectorErrorResolver.getStageException(var10, new StageException(WebClientError.WEB_CLIENT_RUNTIME_0019, new Object[]{Thread.currentThread().getName(), var10.toString(), var10}));
      }

      return this;
   }

   public void close() throws Exception {
      try {
         this.requestPlan.close();
      } catch (Exception var2) {
         logger.warn("Unable to close plan: {}", this.requestPlan, var2);
      }

   }
}
