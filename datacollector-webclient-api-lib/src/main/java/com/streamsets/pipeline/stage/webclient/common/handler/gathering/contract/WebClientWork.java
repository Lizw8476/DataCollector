package com.streamsets.pipeline.stage.webclient.common.handler.gathering.contract;

import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.work.WebClientWorkOutcome;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.work.WebClientWorkSpecification;
import com.streamsets.pipeline.stage.webclient.common.threading.SlicingSupplier;

public interface WebClientWork extends SlicingSupplier, AutoCloseable {
   WebClientWorkSpecification getSpecification();

   WebClientWorkOutcome getOutcome();

   void setOutcome(WebClientWorkOutcome var1);
}
