package com.streamsets.pipeline.stage.webclient.common.handler.gathering.runner.quest;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.webclient.common.condition.DataCollectorErrorResolver;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.contract.WebClientQuest;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.contract.WebClientWork;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.quest.WebClientQuestOutcome;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.quest.WebClientQuestSpecification;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.work.WebClientWorkSpecification;
import com.streamsets.pipeline.stage.webclient.common.model.BatchWriteMode;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WebClientContinuousQuest extends WebClientBaseQuest {
   private static final Logger logger = LoggerFactory.getLogger(WebClientContinuousQuest.class);

   public WebClientContinuousQuest(WebClientRealm realm) {
      super(realm, new WebClientQuestSpecification());
      this.batchWriteMode = BatchWriteMode.Deferred;
   }

   public WebClientQuest get() {
      this.getRealm().getBatchOrchestrator().openBatch();
      this.setOutcome(new WebClientQuestOutcome());

      while(this.getRealm().isActive() && !Thread.currentThread().isInterrupted()) {
         WebClientWorkSpecification workSpecification = new WebClientWorkSpecification();

         try {
            label53:
            switch (this.getRealm().getQuest().getBatchWriteMode()) {
               case Immediate:
                  break;
               case Deferred:
                  WebClientWork requestWork = this.makeWork(workSpecification);
                  CompletableFuture future = CompletableFuture.supplyAsync(requestWork, this.getRealm().getWorkGatheringHandler());
                  WebClientWork replyWork = null;

                  while(true) {
                     if (replyWork != null || !this.getRealm().isActive() || Thread.currentThread().isInterrupted()) {
                        break label53;
                     }

                     try {
                        replyWork = (WebClientWork)future.get(this.getRealm().getBatchOrchestrator().alarm().probe(), TimeUnit.MILLISECONDS);
                     } catch (ExecutionException var7) {
                        throw DataCollectorErrorResolver.getStageException(var7, new StageException(WebClientError.WEB_CLIENT_RUNTIME_0006, new Object[]{var7.toString(), var7}));
                     } catch (InterruptedException var8) {
                        Thread.currentThread().interrupt();
                        throw new InterruptedException();
                     } catch (TimeoutException var9) {
                     }
                  }
               default:
                  throw new StageException(WebClientError.WEB_CLIENT_LINK_0001, new Object[]{this.getRealm().getQuest().getBatchWriteMode()});
            }
         } catch (StageException var10) {
            throw var10;
         } catch (InterruptedException var11) {
            Thread.currentThread().interrupt();
         } catch (Exception var12) {
            throw DataCollectorErrorResolver.getStageException(var12, new StageException(WebClientError.WEB_CLIENT_RUNTIME_0007, new Object[]{Thread.currentThread().getName(), var12.toString(), var12}));
         } catch (Throwable var13) {
            throw DataCollectorErrorResolver.getStageException(var13, new StageException(WebClientError.WEB_CLIENT_RUNTIME_0008, new Object[]{Thread.currentThread().getName(), var13.toString(), var13}));
         }

         if (this.getRealm().getConfiguration().request().requestWaitTime() > 0) {
            try {
               Thread.sleep((long)this.getRealm().getConfiguration().request().requestWaitTime());
            } catch (InterruptedException var6) {
               Thread.currentThread().interrupt();
            }
         }
      }

      this.getRealm().getBatchOrchestrator().disposeBatch(true);
      return this;
   }
}
