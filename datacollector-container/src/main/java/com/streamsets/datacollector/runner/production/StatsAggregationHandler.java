package com.streamsets.datacollector.runner.production;

import com.streamsets.datacollector.runner.BatchImpl;
import com.streamsets.datacollector.runner.ErrorSink;
import com.streamsets.datacollector.runner.EventSink;
import com.streamsets.datacollector.runner.ProcessedSink;
import com.streamsets.datacollector.runner.StagePipe;
import com.streamsets.datacollector.runner.StageRuntime;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.SourceResponseSink;
import com.streamsets.pipeline.api.StageException;
import java.util.List;

public class StatsAggregationHandler {
   private static final String STATS_AGGREGATOR = "statsAggregator";
   private final StageRuntime statsAggregator;

   public StatsAggregationHandler(StageRuntime statsAggregator) {
      this.statsAggregator = statsAggregator;
   }

   public String getInstanceName() {
      return this.statsAggregator.getInfo().getInstanceName();
   }

   public List init(StagePipe.Context context) {
      return this.statsAggregator.init();
   }

   public void handle(String sourceEntity, String sourceOffset, List statsRecords) throws StageException {
      synchronized(this.statsAggregator) {
         this.statsAggregator.execute(sourceOffset, -1, new BatchImpl("statsAggregator", sourceEntity, sourceOffset, statsRecords), null, null, new EventSink(), null, null);
      }
   }

   public void destroy() {
      this.statsAggregator.getStage().destroy();
   }
}
