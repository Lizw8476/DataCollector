package com.streamsets.datacollector.execution.alerts;

import com.codahale.metrics.Counter;
import com.codahale.metrics.Gauge;
import com.codahale.metrics.Histogram;
import com.codahale.metrics.Metric;
import com.codahale.metrics.MetricRegistry;
import com.codahale.metrics.Timer;
import com.streamsets.datacollector.alerts.AlertsUtil;
import com.streamsets.datacollector.config.MetricElement;
import com.streamsets.datacollector.config.MetricType;
import com.streamsets.datacollector.definition.ConcreteELDefinitionExtractor;
import com.streamsets.datacollector.el.ELEvaluator;
import com.streamsets.datacollector.el.ELVariables;
import com.streamsets.datacollector.el.RuleELRegistry;
import com.streamsets.datacollector.metrics.ExtendedMeter;
import com.streamsets.datacollector.metrics.MetricsConfigurator;
import com.streamsets.datacollector.runner.RuntimeStats;
import com.streamsets.datacollector.util.ObserverException;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.Map;

public class MetricRuleEvaluatorHelper {
   private static final String VAL = "value()";
   private static final String TIME_NOW = "time:now()";
   private static final String START_TIME = "pipeline:startTime()";
   private static final ELEvaluator EL_EVALUATOR = new ELEvaluator("condition", false, ConcreteELDefinitionExtractor.get(), RuleELRegistry.getRuleELs("general"));

   public static Metric getMetric(MetricRegistry metrics, String metricId, MetricType metricType) {
      Object metric;
      switch (metricType) {
         case HISTOGRAM:
            metric = MetricsConfigurator.getHistogram(metrics, metricId);
            break;
         case METER:
            metric = MetricsConfigurator.getMeter(metrics, metricId);
            break;
         case COUNTER:
            metric = MetricsConfigurator.getCounter(metrics, metricId);
            break;
         case TIMER:
            metric = MetricsConfigurator.getTimer(metrics, metricId);
            break;
         case GAUGE:
            metric = MetricsConfigurator.getGauge(metrics, metricId);
            break;
         default:
            throw new IllegalArgumentException(Utils.format("Unknown metric type '{}'", new Object[]{metricType}));
      }

      return (Metric)metric;
   }

   public static Object getTimerValue(Timer t, MetricElement metricElement) {
      Object value = null;
      if (t != null) {
         switch (metricElement) {
            case TIMER_COUNT:
               value = t.getCount();
               break;
            case TIMER_M15_RATE:
               value = t.getFifteenMinuteRate();
               break;
            case TIMER_M1_RATE:
               value = t.getOneMinuteRate();
               break;
            case TIMER_M5_RATE:
               value = t.getFiveMinuteRate();
               break;
            case TIMER_MAX:
               value = t.getSnapshot().getMax();
               break;
            case TIMER_MEAN:
               value = t.getSnapshot().getMean();
               break;
            case TIMER_MEAN_RATE:
               value = t.getMeanRate();
               break;
            case TIMER_MIN:
               value = t.getSnapshot().getMin();
               break;
            case TIMER_P50:
               value = t.getSnapshot().getMedian();
               break;
            case TIMER_P75:
               value = t.getSnapshot().get75thPercentile();
               break;
            case TIMER_P95:
               value = t.getSnapshot().get95thPercentile();
               break;
            case TIMER_P98:
               value = t.getSnapshot().get98thPercentile();
               break;
            case TIMER_P99:
               value = t.getSnapshot().get99thPercentile();
               break;
            case TIMER_P999:
               value = t.getSnapshot().get999thPercentile();
               break;
            case TIMER_STD_DEV:
               value = t.getSnapshot().getStdDev();
               break;
            default:
               throw new IllegalArgumentException("Unexpected metric element " + metricElement);
         }
      }

      return value;
   }

   public static Object getCounterValue(Counter counter, MetricElement metricElement) {
      switch (metricElement) {
         case COUNTER_COUNT:
            Object value = counter.getCount();
            return value;
         default:
            throw new IllegalStateException("Unexpected metric element type " + metricElement);
      }
   }

   public static Object getMeterValue(ExtendedMeter meter, MetricElement metricElement) {
      Object value;
      switch (metricElement) {
         case METER_COUNT:
            value = meter.getCount();
            break;
         case METER_H12_RATE:
            value = meter.getTwelveHourRate();
            break;
         case METER_H1_RATE:
            value = meter.getOneHourRate();
            break;
         case METER_H24_RATE:
            value = meter.getTwentyFourHourRate();
            break;
         case METER_H6_RATE:
            value = meter.getSixHourRate();
            break;
         case METER_M15_RATE:
            value = meter.getFifteenMinuteRate();
            break;
         case METER_M1_RATE:
            value = meter.getOneMinuteRate();
            break;
         case METER_M30_RATE:
            value = meter.getThirtyMinuteRate();
            break;
         case METER_M5_RATE:
            value = meter.getFiveMinuteRate();
            break;
         case METER_MEAN_RATE:
            value = meter.getMeanRate();
            break;
         default:
            throw new IllegalStateException("Unexpected metric element type " + metricElement);
      }

      return value;
   }

   public static Object getHistogramValue(Histogram histogram, MetricElement metricElement) {
      Object value;
      switch (metricElement) {
         case HISTOGRAM_COUNT:
            value = histogram.getCount();
            break;
         case HISTOGRAM_MAX:
            value = histogram.getSnapshot().getMax();
            break;
         case HISTOGRAM_MEAN:
            value = histogram.getSnapshot().getMean();
            break;
         case HISTOGRAM_MIN:
            value = histogram.getSnapshot().getMin();
            break;
         case HISTOGRAM_MEDIAN:
            value = histogram.getSnapshot().getMedian();
            break;
         case HISTOGRAM_P75:
            value = histogram.getSnapshot().get75thPercentile();
            break;
         case HISTOGRAM_P95:
            value = histogram.getSnapshot().get95thPercentile();
            break;
         case HISTOGRAM_P98:
            value = histogram.getSnapshot().get98thPercentile();
            break;
         case HISTOGRAM_P99:
            value = histogram.getSnapshot().get99thPercentile();
            break;
         case HISTOGRAM_P999:
            value = histogram.getSnapshot().get999thPercentile();
            break;
         case HISTOGRAM_STD_DEV:
            value = histogram.getSnapshot().getStdDev();
            break;
         default:
            throw new IllegalStateException("Unexpected metric element type " + metricElement);
      }

      return value;
   }

   public static Object getGaugeValue(Gauge gauge, MetricElement metricElement) {
      RuntimeStats runtimeStats = (RuntimeStats)gauge.getValue();
      Long value;
      switch (metricElement) {
         case TIME_OF_LAST_RECEIVED_RECORD:
            value = runtimeStats.getTimeOfLastReceivedRecord();
            break;
         case LAST_BATCH_INPUT_RECORDS_COUNT:
            value = runtimeStats.getLastBatchInputRecordsCount();
            break;
         case LAST_BATCH_OUTPUT_RECORDS_COUNT:
            value = runtimeStats.getLastBatchOutputRecordsCount();
            break;
         case LAST_BATCH_ERROR_RECORDS_COUNT:
            value = runtimeStats.getLastBatchErrorRecordsCount();
            break;
         case LAST_BATCH_ERROR_MESSAGES_COUNT:
            value = runtimeStats.getLastBatchErrorMessagesCount();
            break;
         default:
            throw new IllegalStateException("Unexpected metric element type " + metricElement);
      }

      return value;
   }

   public static boolean evaluate(long pipelineStartTime, Object value, String condition) throws ObserverException {
      String predicateWithValue = condition.replace("value()", String.valueOf(value)).replace("time:now()", System.currentTimeMillis() + "").replace("pipeline:startTime()", pipelineStartTime + "");
      return AlertsUtil.evaluateExpression(predicateWithValue, new ELVariables(), EL_EVALUATOR);
   }

   public static Object getMetricValue(MetricElement metricElement, MetricType metricType, Metric metric) throws ObserverException {
      Object value;
      switch (metricType) {
         case HISTOGRAM:
            value = getHistogramValue((Histogram)metric, metricElement);
            break;
         case METER:
            value = getMeterValue((ExtendedMeter)metric, metricElement);
            break;
         case COUNTER:
            value = getCounterValue((Counter)metric, metricElement);
            break;
         case TIMER:
            value = getTimerValue((Timer)metric, metricElement);
            break;
         case GAUGE:
            value = getGaugeValue((Gauge)metric, metricElement);
            break;
         default:
            throw new IllegalArgumentException(Utils.format("Unknown metric type '{}'", new Object[]{metricType}));
      }

      return value;
   }

   public static Object getMetricValue(MetricRegistry metrics, String metricId, MetricType metricType, MetricElement metricElement) throws ObserverException {
      if (metricElement.isOneOf(MetricElement.CURRENT_BATCH_AGE, MetricElement.TIME_IN_CURRENT_STAGE)) {
         switch (metricElement) {
            case CURRENT_BATCH_AGE:
               return getTimeFromRunner(metrics, "batchStartTime");
            case TIME_IN_CURRENT_STAGE:
               return getTimeFromRunner(metrics, "stageStartTime");
            default:
               throw new IllegalStateException(Utils.format("Unknown metric type '{}'", new Object[]{metricType}));
         }
      } else {
         Metric metric = getMetric(metrics, metricId, metricType);
         return metric != null ? getMetricValue(metricElement, metricType, metric) : null;
      }
   }

   private static long getTimeFromRunner(MetricRegistry metrics, String runnerMetricName) {
      RuntimeStats runtimeStats = (RuntimeStats)((Gauge)getMetric(metrics, "RuntimeStatsGauge.gauge", MetricType.GAUGE)).getValue();
      long totalRunners = runtimeStats.getTotalRunners();
      long currentTime = System.currentTimeMillis();
      long maxTime = 0L;

      for(int runnerId = 0; (long)runnerId < totalRunners; ++runnerId) {
         Map runnerMetrics = (Map)((Gauge)getMetric(metrics, "runner." + runnerId, MetricType.GAUGE)).getValue();
         long value = (Long)runnerMetrics.getOrDefault(runnerMetricName, 0L);
         if (value != 0L) {
            long runTime = currentTime - value;
            if (maxTime < runTime) {
               maxTime = runTime;
            }
         }
      }

      return maxTime;
   }
}
