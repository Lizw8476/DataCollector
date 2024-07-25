package com.streamsets.pipeline.api.base;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Iterator;

public abstract class RecordTarget extends BaseTarget {
   public void write(Batch batch) throws StageException {
      Iterator it = batch.getRecords();
      if (!it.hasNext()) {
         this.emptyBatch();
      } else {
         while(it.hasNext()) {
            Record record = (Record)it.next();

            try {
               this.write(record);
            } catch (OnRecordErrorException var5) {
               switch (((Target.Context)this.getContext()).getOnErrorRecord()) {
                  case DISCARD:
                     break;
                  case TO_ERROR:
                     ((Target.Context)this.getContext()).toError(record, var5);
                     break;
                  case STOP_PIPELINE:
                     throw var5;
                  default:
                     throw new IllegalStateException(Utils.format("It should never happen. OnError '{}'", ((Target.Context)this.getContext()).getOnErrorRecord(), var5));
               }
            }
         }
      }

   }

   protected abstract void write(Record var1) throws StageException;

   protected void emptyBatch() throws StageException {
   }
}
