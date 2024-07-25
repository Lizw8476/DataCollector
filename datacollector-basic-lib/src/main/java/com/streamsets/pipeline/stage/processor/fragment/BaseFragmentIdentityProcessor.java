package com.streamsets.pipeline.stage.processor.fragment;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.api.base.SingleLaneRecordProcessor;

public abstract class BaseFragmentIdentityProcessor extends SingleLaneRecordProcessor {
   protected void process(Record record, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      batchMaker.addRecord(record);
   }
}
