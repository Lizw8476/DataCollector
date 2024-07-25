package com.streamsets.pipeline.stage.webclient.common.handler.gathering.contract;

import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.plan.WebClientPlanOutcome;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.plan.WebClientPlanSpecification;
import com.streamsets.pipeline.stage.webclient.common.threading.SlicingSupplier;

public interface WebClientPlan extends SlicingSupplier, AutoCloseable {
   WebClientPlanSpecification getSpecification();

   WebClientPlanOutcome getOutcome();

   void setOutcome(WebClientPlanOutcome var1);
}
