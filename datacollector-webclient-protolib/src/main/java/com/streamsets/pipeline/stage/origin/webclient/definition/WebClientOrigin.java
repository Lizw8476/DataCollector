package com.streamsets.pipeline.stage.origin.webclient.definition;

import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BasePushSource;
import com.streamsets.pipeline.stage.webclient.common.condition.DataCollectorErrorResolver;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientException;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.definition.WebClientGroup;
import com.streamsets.pipeline.stage.webclient.common.definition.WebClientSetting;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.contract.WebClientQuest;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.runner.quest.WebClientContinuousQuest;
import com.streamsets.pipeline.stage.webclient.common.model.WebClientStageSource;
import com.streamsets.pipeline.stage.webclient.common.offset.WebClientOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WebClientOrigin extends BasePushSource {
   private static final Logger logger = LoggerFactory.getLogger(WebClientOrigin.class);
   private final WebClientConfiguration configuration;
   private WebClientRealm realm;

   public WebClientOrigin(WebClientConfiguration configuration) {
      this.configuration = configuration;
   }

   protected List init() {
      List issues = new ArrayList();

      try {
         issues.addAll(super.init());

         try {
            this.setRealm(new WebClientRealm(WebClientOrigin.class, WebClientStageSource.Origin, this.getInfo(), this.getContext(), this.getConfiguration(), new WebClientOriginBatchOrchestrator()));
         } catch (Exception var4) {
            issues.add(this.getContext().createConfigIssue(WebClientGroup.Connection.getLabel(), this.configuration.rootSetting(WebClientSetting.dataInterchangePattern), WebClientError.WEB_CLIENT_SETUP_0000, new Object[]{DataCollectorErrorResolver.getExceptionMessage(var4)}));
         }

         logger.info("Initializing Web Client Origin (identified by {})", this.getRealm() == null ? "<No Realm>" : this.getRealm().getInstance());
         this.getConfiguration().init(this.getContext(), this.configuration, issues);
         if (this.getRealm() != null) {
            try {
               this.getRealm().prepare();
            } catch (WebClientException var3) {
               issues.add(((PushSource.Context)this.getRealm().getContext()).createConfigIssue(WebClientGroup.Connection.getLabel(), this.configuration.rootSetting(WebClientSetting.dataInterchangePattern), var3.getErrorCode(), var3.getParameters()));
            }
         } else {
            issues.add(this.getContext().createConfigIssue(WebClientGroup.Connection.getLabel(), this.configuration.rootSetting(WebClientSetting.dataInterchangePattern), WebClientError.WEB_CLIENT_SETUP_0003, new Object[0]));
         }

         logger.info("Initialization of Web Client Origin (identified by {}) finished with {} issues", this.getRealm() == null ? "<No Realm>" : this.getRealm().getInstance(), issues.size());
      } catch (Exception var5) {
         if (issues.isEmpty()) {
            throw var5;
         }
      }

      return issues;
   }

   public void produce(Map offset, int maxBatchSize) {
      logger.debug("Starting Web Client Origin (identified by {}) batch processing", this.getRealm().getInstance());
      this.getRealm().getProducing().set(true);
      this.getRealm().setMaxBatchSize(this.makeMaxBatchSize(maxBatchSize));
      this.getRealm().setMaxBatchWaitTime(this.makeMaxBatchWaitTime());

      try {
         this.readOffset(offset);
         this.getRealm().setQuest(new WebClientContinuousQuest(this.getRealm()));
         WebClientQuest requestQuest = this.getRealm().getQuest();
         CompletableFuture future = CompletableFuture.supplyAsync(requestQuest, this.getRealm().getQuestGatheringHandler());
         WebClientQuest replyQuest = null;

         while(replyQuest == null && this.getRealm().isActive() && !Thread.currentThread().isInterrupted()) {
            try {
               replyQuest = (WebClientQuest)future.get(this.getRealm().getBatchOrchestrator().alarm().probe(), TimeUnit.MILLISECONDS);
            } catch (TimeoutException var43) {
               requestQuest.cut();
            } catch (InterruptedException var44) {
               Thread.currentThread().interrupt();
            }
         }
      } catch (StageException var45) {
         throw var45;
      } catch (Exception var46) {
         throw DataCollectorErrorResolver.getStageException(var46, new StageException(WebClientError.WEB_CLIENT_RUNTIME_0000, new Object[]{Thread.currentThread().getName(), var46.toString(), var46}));
      } catch (Throwable var47) {
         throw DataCollectorErrorResolver.getStageException(var47, new StageException(WebClientError.WEB_CLIENT_RUNTIME_0001, new Object[]{Thread.currentThread().getName(), var47.toString(), var47}));
      } finally {
         this.showOffset();
         logger.debug("Web Client Origin (identified by {}) finished batch processing", this.getRealm().getInstance());
         if (this.getRealm().getQuest() != null) {
            try {
               this.getRealm().getQuest().close();
            } catch (Exception var41) {
               logger.warn("Unexpected exception closing quest", var41);
            } finally {
               this.getRealm().setQuest(null);
            }
         }

      }

   }

   private void readOffset(Map offset) {
      this.getRealm().setOffset(offset);
      if (offset != null && !offset.isEmpty()) {
         this.getRealm().getOffsetManager().deserialize((String)offset.get("offset"));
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
      logger.info("Destroying Web Client Origin (identified by {})", this.getRealm() == null ? "<No Realm>" : this.getRealm().getInstance());
      if (this.getRealm() != null) {
         this.getRealm().getProducing().set(false);
         this.getRealm().getShutdown().set(true);
         this.getRealm().teardown();
      }

      super.destroy();
      logger.info("Web Client Origin (identified by {}) destroyed successfully", this.getRealm() == null ? "<No Realm>" : this.getRealm().getInstance());
   }

   public int getNumberOfThreads() {
      return -1;
   }

   protected PushSource.Context getContext() {
      return (PushSource.Context)super.getContext();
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

   public WebClientOrigin setRealm(WebClientRealm realm) {
      this.realm = realm;
      return this;
   }

   private int makeMaxBatchSize(int maxBatchSize) {
      return this.getContext().isPreview() ? 10 : Math.min(this.getConfiguration().output().maxBatchSize(), maxBatchSize);
   }

   private int makeMaxBatchWaitTime() {
      return this.getContext().isPreview() ? 5000 : this.getConfiguration().output().maxBatchWaitTime();
   }
}
