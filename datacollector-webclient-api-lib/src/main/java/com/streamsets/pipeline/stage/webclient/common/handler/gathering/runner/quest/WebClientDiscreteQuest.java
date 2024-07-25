package com.streamsets.pipeline.stage.webclient.common.handler.gathering.runner.quest;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.stage.webclient.common.condition.DataCollectorErrorResolver;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.contract.WebClientQuest;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.contract.WebClientWork;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.quest.WebClientQuestOutcome;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.quest.WebClientQuestSpecification;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.work.WebClientWorkSpecification;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.runner.work.WebClientOneStepWork;
import com.streamsets.pipeline.stage.webclient.common.model.BatchWriteMode;
import java.util.ArrayDeque;
import java.util.Iterator;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WebClientDiscreteQuest extends WebClientBaseQuest {
   private static final Logger logger = LoggerFactory.getLogger(WebClientDiscreteQuest.class);
   private final Batch batch;

   public WebClientDiscreteQuest(WebClientRealm realm, Batch batch) {
      this(realm, (SingleLaneProcessor.SingleLaneBatchMaker)null, batch);
   }

   public WebClientDiscreteQuest(WebClientRealm realm, SingleLaneProcessor.SingleLaneBatchMaker batchMaker, Batch batch) {
      super(realm, new WebClientQuestSpecification());
      this.batchWriteMode = BatchWriteMode.Deferred;
      this.getRealm().getBatchOrchestrator().setBatchMaker(batchMaker);
      this.batch = batch;
   }

   public WebClientQuest get() {
      this.getRealm().getBatchOrchestrator().openBatch();
      switch (this.getRealm().getConfiguration().request().groupingStyle()) {
         case Record:
            this.processByRecord();
            break;
         case Batch:
            this.processByBatch();
            break;
         default:
            throw new StageException(WebClientError.WEB_CLIENT_LINK_0003, new Object[]{this.getRealm().getConfiguration().request().groupingStyle().name()});
      }

      this.getRealm().getBatchOrchestrator().disposeBatch(true);
      return this;
   }

   private WebClientQuest processByRecord() {
      this.getRealm().getBatchOrchestrator().disposeBatch(true);
      this.setOutcome(new WebClientQuestOutcome());
      Iterator records = this.batch.getRecords();
      ArrayDeque futureList = new ArrayDeque(this.batch.getSize());

      while(records.hasNext() && this.getRealm().isActive() && !Thread.currentThread().isInterrupted()) {
         try {
            Record inputRecord = (Record)records.next();
            WebClientWorkSpecification specification = new WebClientWorkSpecification(inputRecord);
            WebClientWork requestWork = new WebClientOneStepWork(this.getRealm(), specification);
            futureList.offer(CompletableFuture.supplyAsync(requestWork, this.getRealm().getWorkGatheringHandler()));

            CompletableFuture future;
            while((future = (CompletableFuture)futureList.poll()) != null && this.getRealm().isActive()) {
               WebClientWork responseWork = null;

               while(responseWork == null && this.getRealm().isActive() && !Thread.currentThread().isInterrupted()) {
                  try {
                     responseWork = (WebClientWork)future.get(this.getRealm().getBatchOrchestrator().alarm().probe(), TimeUnit.MILLISECONDS);
                     switch (this.getRealm().getQuest().getBatchWriteMode()) {
                        case Immediate:
                        case Deferred:
                           break;
                        default:
                           throw new StageException(WebClientError.WEB_CLIENT_LINK_0001, new Object[]{this.getRealm().getQuest().getBatchWriteMode()});
                     }
                  } catch (ExecutionException var9) {
                     throw DataCollectorErrorResolver.getStageException(var9, new StageException(WebClientError.WEB_CLIENT_RUNTIME_0009, new Object[]{var9.toString(), var9}));
                  } catch (InterruptedException var10) {
                     Thread.currentThread().interrupt();
                     throw new InterruptedException();
                  } catch (TimeoutException var11) {
                     this.getRealm().getBatchOrchestrator().writeBatch(null);
                  }
               }
            }
         } catch (StageException var12) {
            throw var12;
         } catch (InterruptedException var13) {
            Thread.currentThread().interrupt();
         } catch (Exception var14) {
            throw DataCollectorErrorResolver.getStageException(var14, new StageException(WebClientError.WEB_CLIENT_RUNTIME_0010, new Object[]{Thread.currentThread().getName(), var14.toString(), var14}));
         } catch (Throwable var15) {
            throw DataCollectorErrorResolver.getStageException(var15, new StageException(WebClientError.WEB_CLIENT_RUNTIME_0011, new Object[]{Thread.currentThread().getName(), var15.toString(), var15}));
         }
      }

      this.getRealm().getBatchOrchestrator().disposeBatch(true);
      return this;
   }

   private WebClientQuest processByBatch() {
      this.getRealm().getBatchOrchestrator().disposeBatch(true);
      this.setOutcome(new WebClientQuestOutcome());
      ArrayDeque futureList = new ArrayDeque(this.batch.getSize());
      if (this.batch.getSize() > 0 && this.getRealm().isActive() && !Thread.currentThread().isInterrupted()) {
         try {
            WebClientWorkSpecification specification = new WebClientWorkSpecification(this.batch);
            WebClientWork requestWork = new WebClientOneStepWork(this.getRealm(), specification);
            futureList.offer(CompletableFuture.supplyAsync(requestWork, this.getRealm().getWorkGatheringHandler()));

            CompletableFuture future;
            while((future = (CompletableFuture)futureList.poll()) != null && this.getRealm().isActive()) {
               WebClientWork replyWork = null;

               while(replyWork == null && this.getRealm().isActive() && !Thread.currentThread().isInterrupted()) {
                  try {
                     replyWork = (WebClientWork)future.get(this.getRealm().getBatchOrchestrator().alarm().probe(), TimeUnit.MILLISECONDS);
                     switch (this.getRealm().getQuest().getBatchWriteMode()) {
                        case Immediate:
                        case Deferred:
                           break;
                        default:
                           throw new StageException(WebClientError.WEB_CLIENT_LINK_0001, new Object[]{this.getRealm().getQuest().getBatchWriteMode()});
                     }
                  } catch (ExecutionException var7) {
                     throw DataCollectorErrorResolver.getStageException(var7, new StageException(WebClientError.WEB_CLIENT_RUNTIME_0012, new Object[]{var7.toString(), var7}));
                  } catch (InterruptedException var8) {
                     Thread.currentThread().interrupt();
                     throw new InterruptedException();
                  } catch (TimeoutException var9) {
                  }
               }
            }
         } catch (StageException var10) {
            throw var10;
         } catch (InterruptedException var11) {
            Thread.currentThread().interrupt();
         } catch (Exception var12) {
            throw DataCollectorErrorResolver.getStageException(var12, new StageException(WebClientError.WEB_CLIENT_RUNTIME_0013, new Object[]{Thread.currentThread().getName(), var12.toString(), var12}));
         } catch (Throwable var13) {
            throw DataCollectorErrorResolver.getStageException(var13, new StageException(WebClientError.WEB_CLIENT_RUNTIME_0014, new Object[]{Thread.currentThread().getName(), var13.toString(), var13}));
         }
      }

      this.getRealm().getBatchOrchestrator().disposeBatch(true);
      return this;
   }
}
