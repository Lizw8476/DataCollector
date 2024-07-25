package com.streamsets.pipeline.stage.webclient.common.handler.gathering.runner.plan;

import com.streamsets.pipeline.stage.web.service.adapter.WebClientOkHttp;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.plan.WebClientPlanSpecification;

public class OkHttpBasePlan extends WebClientBasePlan {
   private final WebClientOkHttp adapter;

   public OkHttpBasePlan(WebClientRealm realm, WebClientOkHttp adapter, WebClientPlanSpecification specification) {
      super(realm, specification);
      this.adapter = adapter;
   }
}
