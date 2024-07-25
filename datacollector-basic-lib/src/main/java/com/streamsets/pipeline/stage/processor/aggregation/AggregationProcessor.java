package com.streamsets.pipeline.stage.processor.aggregation;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

public class AggregationProcessor extends SingleLaneProcessor {
   private static final String EVALUATORS = "evaluators";
   private static final String EVENT_RECORDS_QUEUE = "event.records.queue";
   private final AggregationConfigBean config;
   private AggregationEvaluators evaluators;
   private BlockingQueue eventRecordsQueue;

   public AggregationProcessor(AggregationConfigBean config) {
      this.config = config;
   }

   protected List init() {
      List configIssues = super.init();
      if (configIssues.isEmpty()) {
         configIssues.addAll(this.config.init((Processor.Context)this.getContext()));
         if (configIssues.isEmpty()) {
            Map stageRunnerSharedMap = ((Processor.Context)this.getContext()).getStageRunnerSharedMap();
            synchronized(stageRunnerSharedMap) {
               this.evaluators = (AggregationEvaluators)stageRunnerSharedMap.get("evaluators");
               this.eventRecordsQueue = (BlockingQueue)stageRunnerSharedMap.get("event.records.queue");
               if (this.evaluators == null) {
                  this.eventRecordsQueue = this.createEventRecordsQueue();
                  stageRunnerSharedMap.put("event.records.queue", this.eventRecordsQueue);
                  this.evaluators = new AggregationEvaluators((Processor.Context)this.getContext(), this.config, this.eventRecordsQueue);
                  this.evaluators.init();
                  stageRunnerSharedMap.put("evaluators", this.evaluators);
               }
            }
         }
      }

      return configIssues;
   }

   public void process(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker singleLaneBatchMaker) throws StageException {
      Iterator it = batch.getRecords();

      while(it.hasNext()) {
         Record record = (Record)it.next();
         this.evaluators.evaluate(record);
         singleLaneBatchMaker.addRecord(record);
      }

      this.publishEventRecordsIfAny();
   }

   public void destroy() {
      Class var1 = AggregationProcessor.class;
      synchronized(AggregationProcessor.class) {
         if (this.evaluators != null && ((Processor.Context)this.getContext()).getStageRunnerSharedMap().get("evaluators") != null) {
            this.evaluators.destroy();
            this.evaluators = null;
            this.publishEventRecordsIfAny();
            ((Processor.Context)this.getContext()).getStageRunnerSharedMap().remove("evaluators");
         }
      }

      super.destroy();
   }

   @VisibleForTesting
   AggregationEvaluators getEvaluators() {
      return this.evaluators;
   }

   private synchronized void publishEventRecordsIfAny() {
      if (this.eventRecordsQueue.size() > 0) {
         List eventList = new ArrayList();
         this.eventRecordsQueue.drainTo(eventList);
         Iterator var2 = eventList.iterator();

         while(var2.hasNext()) {
            EventRecord r = (EventRecord)var2.next();
            ((Processor.Context)this.getContext()).toEvent(r);
         }
      }

   }

   @VisibleForTesting
   BlockingQueue createEventRecordsQueue() {
      int size = 0;
      if (this.config.perAggregatorEvents) {
         size += this.config.aggregatorConfigs.size();
      }

      if (this.config.allAggregatorsEvent) {
         ++size;
      }

      size = size > 0 ? size * 3 : 1;
      return new ArrayBlockingQueue(size);
   }
}
