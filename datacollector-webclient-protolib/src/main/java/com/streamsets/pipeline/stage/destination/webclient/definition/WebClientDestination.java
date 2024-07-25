package com.streamsets.pipeline.stage.destination.webclient.definition;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.stage.webclient.common.condition.DataCollectorErrorResolver;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientException;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.definition.WebClientGroup;
import com.streamsets.pipeline.stage.webclient.common.definition.WebClientSetting;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.contract.WebClientQuest;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.runner.quest.WebClientDiscreteQuest;
import com.streamsets.pipeline.stage.webclient.common.model.WebClientStageSource;
import com.streamsets.pipeline.stage.webclient.common.offset.WebClientOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WebClientDestination extends BaseTarget {
   private static final Logger logger = LoggerFactory.getLogger(WebClientDestination.class);
   private final WebClientConfiguration configuration;
   private WebClientRealm realm;

   public WebClientDestination(WebClientConfiguration configuration) {
      this.configuration = configuration;
   }

   protected List init() {
      List issues = new ArrayList();

      try {
         issues.addAll(super.init());

         try {
            this.setRealm(new WebClientRealm(WebClientDestination.class, WebClientStageSource.Destination, this.getInfo(), this.getContext(), this.getConfiguration(), new WebClientDestinationBatchOrchestrator()));
         } catch (Exception var4) {
            issues.add(this.getContext().createConfigIssue(WebClientGroup.Connection.getLabel(), this.configuration.rootSetting(WebClientSetting.dataInterchangePattern), WebClientError.WEB_CLIENT_SETUP_0002, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var4)}));
         }

         logger.info("Initializing Web Client Destination (identified by {})", this.getRealm() == null ? "<No Realm>" : this.getRealm().getInstance());
         this.getConfiguration().init(this.getContext(), this.configuration, issues);
         if (this.getRealm() != null) {
            try {
               this.getRealm().prepare();
            } catch (WebClientException var3) {
               issues.add(((Target.Context)this.getRealm().getContext()).createConfigIssue(WebClientGroup.Connection.getLabel(), this.configuration.rootSetting(WebClientSetting.dataInterchangePattern), var3.getErrorCode(), var3.getParameters()));
            }
         } else {
            issues.add(this.getContext().createConfigIssue(WebClientGroup.Connection.getLabel(), this.configuration.rootSetting(WebClientSetting.dataInterchangePattern), WebClientError.WEB_CLIENT_SETUP_0005, new Object[0]));
         }

         logger.info("Initialization of Web Client Destination (identified by {}) finished with {} issues", this.getRealm() == null ? "<No Realm>" : this.getRealm().getInstance(), issues.size());
      } catch (Exception var5) {
         if (issues.isEmpty()) {
            throw var5;
         }
      }

      return issues;
   }

   public void write(Batch batch) {
      logger.debug("Starting Web Client Destination (identified by {}) batch processing", this.getRealm().getInstance());
      this.getRealm().getProducing().set(true);
      this.getRealm().setMaxBatchSize(this.makeMaxBatchSize());
      this.getRealm().setMaxBatchWaitTime(this.makeMaxBatchWaitTime());

      try {
         this.readOffset(batch.getSourceOffset());
         this.getRealm().setQuest(new WebClientDiscreteQuest(this.getRealm(), batch));
         WebClientQuest requestQuest = this.getRealm().getQuest();
         CompletableFuture future = CompletableFuture.supplyAsync(requestQuest, this.getRealm().getQuestGatheringHandler());
         WebClientQuest replyQuest = null;

         while(replyQuest == null && this.getRealm().isActive() && !Thread.currentThread().isInterrupted()) {
            try {
               replyQuest = (WebClientQuest)future.get(this.getRealm().getBatchOrchestrator().alarm().probe(), TimeUnit.MILLISECONDS);
            } catch (TimeoutException var42) {
               this.getRealm().getBatchOrchestrator().writeBatch(null);
            } catch (InterruptedException var43) {
               Thread.currentThread().interrupt();
            }
         }
      } catch (StageException var44) {
         throw var44;
      } catch (Exception var45) {
         throw DataCollectorErrorResolver.getStageException(var45, new StageException(WebClientError.WEB_CLIENT_RUNTIME_0004, new Object[]{Thread.currentThread().getName(), var45.toString(), var45}));
      } catch (Throwable var46) {
         throw DataCollectorErrorResolver.getStageException(var46, new StageException(WebClientError.WEB_CLIENT_RUNTIME_0005, new Object[]{Thread.currentThread().getName(), var46.toString(), var46}));
      } finally {
         this.showOffset();
         logger.debug("Web Client Destination (identified by {}) finished batch processing", this.getRealm().getInstance());
         if (this.getRealm().getQuest() != null) {
            try {
               this.getRealm().getQuest().close();
            } catch (Exception var40) {
               logger.warn("Unexpected exception closing quest", var40);
            } finally {
               this.getRealm().setQuest(null);
            }
         }

      }

   }

   private void readOffset(String offset) {
      this.getRealm().setOffset(offset);
      if (offset != null && !offset.isEmpty()) {
         this.getRealm().getOffsetManager().deserialize(offset);
      } else {
         this.getRealm().getOffsetManager().deserialize(null);
      }

      if (logger.isDebugEnabled()) {
         logger.info("Input offset (string): {}", this.getRealm().getOffsetManager().getCurrentOffsetString());
         logger.info("Input offset (entity): {}", this.getRealm().getOffsetManager().getCurrentOffsetEntity() == null ? "<null>" : ((WebClientOffset)this.getRealm().getOffsetManager().getCurrentOffsetEntity()).toString());
      }

   }

   private void showOffset() {
      this.getRealm().getOffsetManager().serialize();
      if (logger.isDebugEnabled()) {
         logger.debug("Output offset (entity): {}", this.getRealm().getOffsetManager().getCurrentOffsetEntity() == null ? "<null>" : ((WebClientOffset)this.getRealm().getOffsetManager().getCurrentOffsetEntity()).toString());
         logger.debug("Output offset (string): {}", this.getRealm().getOffsetManager().getCurrentOffsetString());
      }

   }

   public void destroy() {
      logger.info("Destroying Web Client Destination (identified by {})", this.getRealm() == null ? "<No Realm>" : this.getRealm().getInstance());
      if (this.getRealm() != null) {
         this.getRealm().getProducing().set(false);
         this.getRealm().getShutdown().set(true);
         this.getRealm().teardown();
      }

      super.destroy();
      logger.info("Web Client Destination (identified by {}) destroyed successfully", this.getRealm() == null ? "<No Realm>" : this.getRealm().getInstance());
   }

   protected Target.Context getContext() {
      return (Target.Context)super.getContext();
   }

   protected Stage.Info getInfo() {
      return super.getInfo();
   }

   public WebClientConfiguration getConfiguration() {
      return this.configuration;
   }

   public WebClientRealm getRealm() {
      return this.realm;
   }

   public WebClientDestination setRealm(WebClientRealm realm) {
      this.realm = realm;
      return this;
   }

   private int makeMaxBatchSize() {
      return Integer.MIN_VALUE;
   }

   private int makeMaxBatchWaitTime() {
      return Integer.MIN_VALUE;
   }
}
