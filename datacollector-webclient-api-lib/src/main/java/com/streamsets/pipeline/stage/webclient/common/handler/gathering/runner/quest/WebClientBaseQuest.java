package com.streamsets.pipeline.stage.webclient.common.handler.gathering.runner.quest;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.contract.WebClientQuest;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.contract.WebClientWork;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.quest.WebClientQuestOutcome;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.quest.WebClientQuestSpecification;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.work.WebClientWorkSpecification;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.runner.work.WebClientOneStepWork;
import com.streamsets.pipeline.stage.webclient.common.model.BatchWriteMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class WebClientBaseQuest implements WebClientQuest {
   private static final Logger logger = LoggerFactory.getLogger(WebClientBaseQuest.class);
   protected BatchWriteMode batchWriteMode;
   private final WebClientRealm realm;
   private final WebClientQuestSpecification specification;
   private WebClientQuestOutcome outcome;

   protected WebClientBaseQuest(WebClientRealm realm, WebClientQuestSpecification specification) {
      this.realm = realm;
      this.specification = specification;
   }

   protected WebClientWork makeWork(WebClientWorkSpecification workSpecification) {
      switch (this.getRealm().getConfiguration().connection().dataInterchangePattern()) {
         case OneStep:
            return new WebClientOneStepWork(this.getRealm(), workSpecification);
         default:
            throw new StageException(WebClientError.WEB_CLIENT_LINK_0000, new Object[]{this.getRealm().getConfiguration().connection().dataInterchangePattern().name()});
      }
   }

   public void cut() {
      this.getRealm().getBatchOrchestrator().writeBatch(null);
   }

   public BatchWriteMode getBatchWriteMode() {
      return this.batchWriteMode;
   }

   public WebClientRealm getRealm() {
      return this.realm;
   }

   public WebClientQuestSpecification getSpecification() {
      return this.specification;
   }

   public WebClientQuestOutcome getOutcome() {
      return this.outcome;
   }

   public void setOutcome(WebClientQuestOutcome outcome) {
      this.outcome = outcome;
   }

   public void close() throws Exception {
   }
}
