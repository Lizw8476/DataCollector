package com.streamsets.pipeline.api.base;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Iterator;

public abstract class SingleLaneRecordProcessor extends SingleLaneProcessor {
   public void process(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      Iterator it = batch.getRecords();
      if (!it.hasNext()) {
         this.emptyBatch(batchMaker);
      } else {
         while(it.hasNext()) {
            Record record = (Record)it.next();

            try {
               this.process(record, batchMaker);
            } catch (OnRecordErrorException var6) {
               switch (((Processor.Context)this.getContext()).getOnErrorRecord()) {
                  case DISCARD:
                     break;
                  case TO_ERROR:
                     ((Processor.Context)this.getContext()).toError(record, var6);
                     break;
                  case STOP_PIPELINE:
                     throw var6;
                  default:
                     throw new IllegalStateException(Utils.format("It should never happen. OnError '{}'", ((Processor.Context)this.getContext()).getOnErrorRecord(), var6));
               }
            }
         }
      }

   }

   protected abstract void process(Record var1, SingleLaneProcessor.SingleLaneBatchMaker var2) throws StageException;

   protected void emptyBatch(SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
   }
}
