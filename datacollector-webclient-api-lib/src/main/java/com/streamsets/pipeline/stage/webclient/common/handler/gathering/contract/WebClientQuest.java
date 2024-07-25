package com.streamsets.pipeline.stage.webclient.common.handler.gathering.contract;

import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.quest.WebClientQuestOutcome;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.quest.WebClientQuestSpecification;
import com.streamsets.pipeline.stage.webclient.common.model.BatchWriteMode;
import com.streamsets.pipeline.stage.webclient.common.threading.SlicingSupplier;

public interface WebClientQuest extends SlicingSupplier, AutoCloseable {
   BatchWriteMode getBatchWriteMode();

   WebClientQuestSpecification getSpecification();

   WebClientQuestOutcome getOutcome();

   void setOutcome(WebClientQuestOutcome var1);
}
