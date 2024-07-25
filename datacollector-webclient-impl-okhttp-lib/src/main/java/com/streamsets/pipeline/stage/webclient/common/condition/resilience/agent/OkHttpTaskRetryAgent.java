package com.streamsets.pipeline.stage.webclient.common.condition.resilience.agent;

import com.streamsets.pipeline.stage.webclient.common.condition.resilience.context.OkHttpTaskRetryContext;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class OkHttpTaskRetryAgent extends TaskRetryAgent {
   public static final Logger logger = LoggerFactory.getLogger(OkHttpTaskRetryAgent.class);
   private final OkHttpTaskRetryContext context;

   public OkHttpTaskRetryAgent(WebClientRealm realm) {
      super(realm);
      this.context = this.context(realm);
   }

   public OkHttpTaskRetryContext context(WebClientRealm realm) {
      return new OkHttpTaskRetryContext(realm);
   }

   public OkHttpTaskRetryContext context() {
      return this.context;
   }
}
