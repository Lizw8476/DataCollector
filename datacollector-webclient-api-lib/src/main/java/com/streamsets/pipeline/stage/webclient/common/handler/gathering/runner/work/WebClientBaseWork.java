package com.streamsets.pipeline.stage.webclient.common.handler.gathering.runner.work;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.contract.WebClientWork;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.work.WebClientWorkOutcome;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.work.WebClientWorkSpecification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class WebClientBaseWork implements WebClientWork {
   private static final Logger logger = LoggerFactory.getLogger(WebClientBaseWork.class);
   private final WebClientRealm realm;
   private WebClientWorkSpecification specification;
   private WebClientWorkOutcome outcome;

   public WebClientBaseWork(WebClientRealm realm, WebClientWorkSpecification specification) {
      this.realm = realm;
      this.specification = specification;
   }

   public WebClientRealm getRealm() {
      return this.realm;
   }

   public WebClientWorkSpecification getSpecification() {
      return this.specification;
   }

   public WebClientWorkOutcome getOutcome() {
      return this.outcome;
   }

   public void setOutcome(WebClientWorkOutcome outcome) {
      this.outcome = outcome;
   }

   public void cut() {
      this.getRealm().getBatchOrchestrator().writeBatch(null);
   }
}
