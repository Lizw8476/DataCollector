package com.streamsets.pipeline.stage.processor.aggregation;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableList;
import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ext.ContextExtensions;
import com.streamsets.pipeline.api.ext.DataCollectorServices;
import com.streamsets.pipeline.api.ext.json.JsonMapper;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import com.streamsets.pipeline.lib.util.JsonUtil;
import com.streamsets.pipeline.stage.processor.aggregation.aggregator.AggregatorData;
import com.streamsets.pipeline.stage.processor.aggregation.aggregator.Aggregators;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AggregationEvaluators {
   private static final Logger LOG = LoggerFactory.getLogger(AggregationEvaluators.class);
   public static final String ALL_AGGREGATORS_EVENT = ".window.all.aggregators";
   public static final String SINGLE_AGGREGATOR_EVENT = ".window.aggregator";
   private final Processor.Context context;
   private AggregationConfigBean config;
   private final BlockingQueue queue;
   private final List evaluators;
   private Aggregators aggregators;
   private final ScheduledExecutorService executor;
   private long currentWindowCloseTime;

   public AggregationEvaluators(Processor.Context context, AggregationConfigBean config, BlockingQueue queue) {
      this.context = context;
      this.config = config;
      this.queue = queue;
      this.evaluators = new ArrayList();
      this.aggregators = new Aggregators(config.getNumberOfTimeWindows(), config.windowType);
      this.executor = new SafeScheduledExecutorService(1, context.getStageInfo().getInstanceName() + "_" + config.windowType);
   }

   @VisibleForTesting
   long getNowMillis() {
      return System.currentTimeMillis();
   }

   @VisibleForTesting
   long getWindowCloseTimeMilis() {
      return this.currentWindowCloseTime;
   }

   public void init() {
      Iterator var1 = this.config.aggregatorConfigs.iterator();

      while(var1.hasNext()) {
         AggregatorConfig aggregatorConfig = (AggregatorConfig)var1.next();
         if (aggregatorConfig.enabled) {
            this.evaluators.add(new AggregationEvaluator(this.context, this.config.windowType, this.config.getTimeWindowLabel(), aggregatorConfig, this.aggregators));
         }
      }

      long currentTime = this.getNowMillis();
      this.currentWindowCloseTime = this.config.getRollingTimeWindow().getCurrentWindowCloseTimeMillis(this.config.getTimeZone(), currentTime);
      this.aggregators.start(this.currentWindowCloseTime);
      long initialDelay = this.getWindowCloseTimeMilis() - currentTime;
      this.executor.scheduleAtFixedRate(this::closeWindow, initialDelay, this.config.getRollingTimeWindow().getIntervalInMillis(), TimeUnit.MILLISECONDS);
   }

   @VisibleForTesting
   List getEvaluators() {
      return this.evaluators;
   }

   public void destroy() {
      this.executor.shutdownNow();
      Map allAggregatorsDataMap = this.aggregators.stop();
      this.prepareEvents(allAggregatorsDataMap);
   }

   @VisibleForTesting
   void closeWindow() {
      Calendar calendar = Calendar.getInstance(this.config.getTimeZone());
      calendar.setTimeInMillis(this.getWindowCloseTimeMilis());
      Date closeWindowDate = calendar.getTime();
      LOG.debug("Closing window for '{}'", closeWindowDate);
      long newWindowCloseTime = this.config.getRollingTimeWindow().getCurrentWindowCloseTimeMillis(this.config.getTimeZone(), this.getNowMillis());

      try {
         Map data = this.aggregators.roll(newWindowCloseTime);
         this.prepareEvents(data);
      } catch (Exception var6) {
         LOG.error("Error closing window for '{}': {}", new Object[]{closeWindowDate, var6, var6});
      }

   }

   @VisibleForTesting
   void prepareEvents(Map allAggregatorsDataMap) {
      if (!allAggregatorsDataMap.isEmpty() && (this.config.allAggregatorsEvent || this.config.perAggregatorEvents)) {
         List allAggregatorsData = ImmutableList.copyOf(allAggregatorsDataMap.values());
         String sdcId = this.context.getSdcId();
         String pipelineId = this.context.getPipelineId();
         long dataWindowTimeMillis = ((AggregatorData)allAggregatorsData.get(0)).getTime();
         if (this.config.allAggregatorsEvent) {
            String recordSrcId = sdcId + "::" + pipelineId + "::" + dataWindowTimeMillis;
            this.createEventRecord(allAggregatorsData, this.config.windowType + ".window.all.aggregators", recordSrcId);
         }

         if (this.config.perAggregatorEvents) {
            Iterator var10 = allAggregatorsData.iterator();

            while(var10.hasNext()) {
               AggregatorData aggregatorData = (AggregatorData)var10.next();
               String recordSrcId = sdcId + "::" + pipelineId + "::" + aggregatorData.getName() + "::" + dataWindowTimeMillis;
               this.createEventRecord(aggregatorData, this.config.windowType + ".window.aggregator", recordSrcId);
            }
         }
      }

   }

   public void evaluate(Record record) throws StageException {
      Iterator var2 = this.evaluators.iterator();

      while(var2.hasNext()) {
         AggregationEvaluator evaluator = (AggregationEvaluator)var2.next();
         evaluator.evaluate(record);
      }

   }

   private void createEventRecord(Object data, String eventType, String recordSrcId) {
      EventRecord windowRollEvent = this.context.createEventRecord(eventType, 1, recordSrcId);
      JsonMapper json = (JsonMapper)DataCollectorServices.instance().get("com.streamsets.pipeline.api.ext.json.JsonMapper");

      try {
         String jsonData = json.writeValueAsString(data);
         Field field;
         if (this.config.eventRecordWithTextField) {
            field = Field.create(jsonData);
         } else {
            field = JsonUtil.bytesToField((ContextExtensions)this.context, jsonData.getBytes());
         }

         windowRollEvent.set(field);
         this.queue.add(windowRollEvent);
      } catch (StageException | IOException var8) {
         this.context.toError(windowRollEvent, var8);
      }

   }
}
