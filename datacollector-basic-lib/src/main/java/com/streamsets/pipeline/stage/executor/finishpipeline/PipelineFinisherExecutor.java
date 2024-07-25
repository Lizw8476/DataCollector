package com.streamsets.pipeline.stage.executor.finishpipeline;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseExecutor;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.executor.finishpipeline.config.PipelineFinisherConfig;
import java.util.Iterator;
import java.util.List;

public class PipelineFinisherExecutor extends BaseExecutor {
   private final PipelineFinisherConfig config;
   private DefaultErrorRecordHandler errorHandler;

   PipelineFinisherExecutor(PipelineFinisherConfig config) {
      this.config = config;
   }

   public List init() {
      this.errorHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      return super.init();
   }

   public void write(Batch batch) {
      Iterator iterator = batch.getRecords();
      if (this.config.reactToEvents) {
         while(iterator.hasNext()) {
            Record record = (Record)iterator.next();
            if (!(record instanceof EventRecord)) {
               this.errorHandler.onError(new OnRecordErrorException(record, Errors.PIPELINE_FINISHER_001, new Object[0]));
            } else {
               if (((EventRecord)record).getEventType().equals(this.config.eventType)) {
                  ((Target.Context)this.getContext()).finishPipeline(this.config.resetOffset);
                  break;
               }

               this.errorHandler.onError(new OnRecordErrorException(record, Errors.PIPELINE_FINISHER_002, new Object[]{this.config.eventType}));
            }
         }
      } else if (iterator.hasNext()) {
         ((Target.Context)this.getContext()).finishPipeline(this.config.resetOffset);
      }

   }
}
