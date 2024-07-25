package com.streamsets.pipeline.stage.webclient.common.definition;

import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.stage.webclient.common.condition.time.WebClientAlarm;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;

public interface WebClientBatchOrchestrator {
   WebClientAlarm alarm();

   void openBatch();

   void writeBatch(Record var1);

   void closeBatch();

   void disposeBatch(boolean var1);

   int recordCount();

   Record cloneRecord(Record var1, String var2);

   WebClientRealm getRealm();

   void setRealm(WebClientRealm var1);

   SingleLaneProcessor.SingleLaneBatchMaker getBatchMaker();

   void setBatchMaker(SingleLaneProcessor.SingleLaneBatchMaker var1);

   void publishEvent(EventRecord var1);
}
