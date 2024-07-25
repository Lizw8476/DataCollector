package com.streamsets.datacollector.util;

import com.streamsets.datacollector.config.DataRuleDefinition;
import com.streamsets.datacollector.config.DriftRuleDefinition;
import com.streamsets.datacollector.config.MetricElement;
import com.streamsets.datacollector.config.MetricType;
import com.streamsets.datacollector.config.MetricsRuleDefinition;
import com.streamsets.datacollector.config.ThresholdType;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.creation.RuleDefinitionsConfigBean;
import com.streamsets.datacollector.record.RecordImpl;
import com.streamsets.datacollector.runner.production.RulesConfigurationChangeRequest;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Field.Type;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AggregatorUtil {
   private static final Logger LOG = LoggerFactory.getLogger(AggregatorUtil.class);
   public static final String METRIC_RULE_RECORD = "MetricRuleRecord";
   public static final String DATA_RULE_RECORD = "DataRuleRecord";
   public static final String CONFIGURATION_CHANGE = "ConfigurationChange";
   public static final String AGGREGATOR = "Aggregator";
   public static final String METRIC_RULE_CHANGE = "MetricRuleChange";
   public static final String DATA_RULE_CHANGE = "DataRuleChange";
   public static final String DATA_RULE_DISABLED = "DataRuleDisabled";
   public static final String METRIC_RULE_DISABLED = "MetricRuleDisabled";
   public static final String STATS_AGGREGATOR_STAGE = "StatsAggregatorStage";
   public static final String METRIC_JSON_STRING = "MetricJsonString";
   public static final String TIMESTAMP = "timestamp";
   public static final String RULE_ID = "ruleId";
   public static final String PIPELINE_BATCH_DURATION = "pipelineBatchDuration";
   public static final String BATCH_COUNT = "batchCount";
   public static final String BATCH_INPUT_RECORDS = "batchInputRecords";
   public static final String BATCH_OUTPUT_RECORDS = "batchOutputRecords";
   public static final String BATCH_ERROR_RECORDS = "batchErrorRecords";
   public static final String BATCH_ERRORS = "batchErrors";
   public static final String STAGE_BATCH_METRICS = "stageBatchMetrics";
   public static final String PROCESSING_TIME = "processingTime";
   public static final String INPUT_RECORDS = "inputRecords";
   public static final String ERROR_RECORDS = "errorRecords";
   public static final String OUTPUT_RECORDS = "outputRecords";
   public static final String STAGE_ERROR = "stageError";
   public static final String OUTPUT_RECORDS_PER_LANE = "outputRecordsPerLane";
   public static final String METRIC_ALERTS_TO_REMOVE = "metricAlertsToRemove";
   public static final String RULES_TO_REMOVE = "rulesToRemove";
   public static final String METRIC_ID = "metricId";
   public static final String ALERT_TEXT = "alertText";
   public static final String CONDITION = "condition";
   public static final String FAMILY = "family";
   public static final String ENABLED = "enabled";
   public static final String SEND_MAIL = "sendMail";
   public static final String EMAILS = "emails";
   public static final String VALID = "valid";
   public static final String METRIC_ELEMENT = "metricElement";
   public static final String METRIC_TYPE = "metricType";
   public static final String LANE = "lane";
   public static final String LABEL = "label";
   public static final String MIN_VOLUME = "minVolume";
   public static final String STREAM_NAME = "streamName";
   public static final String EVALUATED_RECORDS = "evaluatedRecords";
   public static final String MATCHED_RECORDS = "matchedRecords";
   public static final String SAMPLING_PERCENTAGE = "samplingPercentage";
   public static final String SAMPLING_RECORDS_TO_RETAIN = "samplingRecordsToRetain";
   public static final String THRESHOLD_TYPE = "thresholdType";
   public static final String THRESHOLD_VALUE = "thresholdValue";
   public static final String ALERT_ENABLED = "alertEnabled";
   public static final String METER_ENABLED = "meterEnabled";
   public static final String ALERT_TEXTS = "alertTexts";
   public static final String DRIFT_RULE = "driftRule";
   public static final String IS_AGGREGATED = "isAggregated";
   public static final String METADATA = "metadata";
   public static final String SDC_ID = "sdcId";
   public static final String MASTER_SDC_ID = "masterSdcId";
   public static final String TIME_SERIES_ANALYSIS = "timeSeriesAnalysis";
   public static final String LAST_RECORD = "lastRecord";

   private AggregatorUtil() {
   }

   public static Record createMetricRecord(Map pipelineBatchMetrics) {
      Record record = createRecord("MetricRuleRecord");
      Map map = new HashMap();
      map.put("timestamp", Field.create(System.currentTimeMillis()));
      map.put("pipelineBatchDuration", Field.create(Type.LONG, pipelineBatchMetrics.get("pipelineBatchDuration")));
      map.put("batchCount", Field.create(Type.INTEGER, pipelineBatchMetrics.get("batchCount")));
      map.put("batchInputRecords", Field.create(Type.INTEGER, pipelineBatchMetrics.get("batchInputRecords")));
      map.put("batchOutputRecords", Field.create(Type.INTEGER, pipelineBatchMetrics.get("batchOutputRecords")));
      map.put("batchErrorRecords", Field.create(Type.INTEGER, pipelineBatchMetrics.get("batchErrorRecords")));
      map.put("batchErrors", Field.create(Type.INTEGER, pipelineBatchMetrics.get("batchErrors")));
      Map stageBatchMetrics = (Map)pipelineBatchMetrics.get("stageBatchMetrics");
      Map stageMetrics = new HashMap();
      Iterator var5 = stageBatchMetrics.entrySet().iterator();

      while(var5.hasNext()) {
         Map.Entry entry = (Map.Entry)var5.next();
         Map stageBatchMetricsMap = new HashMap();
         Map value = (Map)entry.getValue();
         stageBatchMetricsMap.put("processingTime", Field.create(Type.LONG, value.get("processingTime")));
         stageBatchMetricsMap.put("inputRecords", Field.create(Type.INTEGER, value.get("inputRecords")));
         stageBatchMetricsMap.put("errorRecords", Field.create(Type.INTEGER, value.get("errorRecords")));
         stageBatchMetricsMap.put("outputRecords", Field.create(Type.INTEGER, value.get("outputRecords")));
         stageBatchMetricsMap.put("stageError", Field.create(Type.INTEGER, value.get("stageError")));
         Map outputRecordsPerLane = (Map)value.get("outputRecordsPerLane");
         Map outputRecordsPerLaneMap = new HashMap();
         if (outputRecordsPerLane != null) {
            Iterator var11 = outputRecordsPerLane.entrySet().iterator();

            while(var11.hasNext()) {
               Map.Entry e = (Map.Entry)var11.next();
               outputRecordsPerLaneMap.put((String)e.getKey(), Field.create((Integer)e.getValue()));
            }
         }

         stageBatchMetricsMap.put("outputRecordsPerLane", Field.create(outputRecordsPerLaneMap));
         stageMetrics.put((String)entry.getKey(), Field.create(stageBatchMetricsMap));
      }

      map.put("stageBatchMetrics", Field.create(stageMetrics));
      record.set(Field.create(map));
      return record;
   }

   public static Record createDataRuleRecord(String ruleId, String lane, long evaluatedRecordCount, long matchingRecordCount, List alertTextForMatchRecords, boolean driftRule) {
      Record record = createRecord("DataRuleRecord");
      Map map = new HashMap();
      map.put("streamName", Field.create(lane));
      map.put("ruleId", Field.create(ruleId));
      map.put("timestamp", Field.create(System.currentTimeMillis()));
      map.put("evaluatedRecords", Field.create(evaluatedRecordCount));
      map.put("matchedRecords", Field.create(matchingRecordCount));
      map.put("driftRule", Field.create(driftRule));
      List alertTextFields = new ArrayList(alertTextForMatchRecords.size());
      Iterator var11 = alertTextForMatchRecords.iterator();

      while(var11.hasNext()) {
         String alertText = (String)var11.next();
         alertTextFields.add(Field.create(alertText));
      }

      map.put("alertTexts", Field.create(alertTextFields));
      record.set(Field.create(map));
      return record;
   }

   public static Record createConfigChangeRequestRecord(RulesConfigurationChangeRequest rulesConfigurationChangeRequest, Map resolvedParameters) {
      RuleDefinitionsConfigBean ruleDefinitionsConfigBean = PipelineBeanCreator.get().createRuleDefinitionsConfigBean(rulesConfigurationChangeRequest.getRuleDefinitions(), new ArrayList(), resolvedParameters);
      List emailIds = ruleDefinitionsConfigBean.emailIDs;
      Record record = createRecord("ConfigurationChange");
      Map map = new HashMap();
      map.put("metricAlertsToRemove", Field.create(createListField(rulesConfigurationChangeRequest.getMetricAlertsToRemove())));
      map.put("rulesToRemove", Field.create(createMapField(rulesConfigurationChangeRequest.getRulesToRemove())));
      map.put("emails", Field.create(createListField(emailIds)));
      map.put("timestamp", Field.create(System.currentTimeMillis()));
      record.set(Field.create(map));
      return record;
   }

   private static List createListField(Collection strings) {
      List fieldList = new ArrayList(strings.size());
      Iterator var2 = strings.iterator();

      while(var2.hasNext()) {
         String s = (String)var2.next();
         fieldList.add(Field.create(s));
      }

      return fieldList;
   }

   private static Map createMapField(Map map) {
      Map mapField = new HashMap();
      Iterator var2 = map.entrySet().iterator();

      while(var2.hasNext()) {
         Map.Entry e = (Map.Entry)var2.next();
         mapField.put((String)e.getKey(), Field.create((String)e.getValue()));
      }

      return mapField;
   }

   private static Record createRecord(String recordSourceId) {
      RecordImpl record = new RecordImpl("Aggregator", recordSourceId, (byte[])null, null);
      record.addStageToStagePath("StatsAggregatorStage");
      record.createTrackingId();
      return record;
   }

   public static Record createMetricRuleChangeRecord(MetricsRuleDefinition metricsRuleDefinition) {
      Record record = createRecord("MetricRuleChange");
      Map map = new HashMap();
      map.put("ruleId", Field.create(metricsRuleDefinition.getId()));
      map.put("metricId", Field.create(metricsRuleDefinition.getMetricId()));
      map.put("alertText", Field.create(metricsRuleDefinition.getAlertText()));
      map.put("condition", Field.create(metricsRuleDefinition.getCondition()));
      map.put("family", Field.create(metricsRuleDefinition.getFamily()));
      map.put("timestamp", Field.create(metricsRuleDefinition.getTimestamp()));
      map.put("enabled", Field.create(metricsRuleDefinition.isEnabled()));
      map.put("sendMail", Field.create(metricsRuleDefinition.isSendEmail()));
      map.put("valid", Field.create(metricsRuleDefinition.isValid()));
      map.put("metricElement", Field.create(metricsRuleDefinition.getMetricElement().name()));
      map.put("metricType", Field.create(metricsRuleDefinition.getMetricType().name()));
      record.set(Field.create(map));
      return record;
   }

   public static Record createMetricRuleDisabledRecord(MetricsRuleDefinition metricsRuleDefinition) {
      Record record = createRecord("MetricRuleDisabled");
      Map map = new HashMap();
      map.put("ruleId", Field.create(metricsRuleDefinition.getId()));
      map.put("timestamp", Field.create(metricsRuleDefinition.getTimestamp()));
      record.set(Field.create(map));
      return record;
   }

   public static Record createDataRuleChangeRecord(DataRuleDefinition dataRuleDefinition) {
      Record record = createRecord("DataRuleChange");
      Map map = new HashMap();
      map.put("ruleId", Field.create(dataRuleDefinition.getId()));
      map.put("alertText", Field.create(dataRuleDefinition.getAlertText()));
      map.put("condition", Field.create(dataRuleDefinition.getCondition()));
      map.put("family", Field.create(dataRuleDefinition.getFamily()));
      map.put("timestamp", Field.create(dataRuleDefinition.getTimestamp()));
      map.put("lane", Field.create(dataRuleDefinition.getLane()));
      map.put("label", Field.create(dataRuleDefinition.getLabel()));
      map.put("minVolume", Field.create(dataRuleDefinition.getMinVolume()));
      map.put("samplingPercentage", Field.create(dataRuleDefinition.getSamplingPercentage()));
      map.put("samplingRecordsToRetain", Field.create(dataRuleDefinition.getSamplingRecordsToRetain()));
      map.put("enabled", Field.create(dataRuleDefinition.isEnabled()));
      map.put("sendMail", Field.create(dataRuleDefinition.isSendEmail()));
      map.put("valid", Field.create(dataRuleDefinition.isValid()));
      map.put("thresholdType", Field.create(dataRuleDefinition.getThresholdType().name()));
      map.put("thresholdValue", Field.create(dataRuleDefinition.getThresholdValue()));
      map.put("alertEnabled", Field.create(dataRuleDefinition.isAlertEnabled()));
      map.put("meterEnabled", Field.create(dataRuleDefinition.isMeterEnabled()));
      map.put("driftRule", Field.create(dataRuleDefinition instanceof DriftRuleDefinition));
      record.set(Field.create(map));
      return record;
   }

   public static Record createDataRuleDisabledRecord(DataRuleDefinition dataRuleDefinition) {
      Record record = createRecord("DataRuleDisabled");
      Map map = new HashMap();
      map.put("ruleId", Field.create(dataRuleDefinition.getId()));
      map.put("lane", Field.create(dataRuleDefinition.getLane()));
      map.put("timestamp", Field.create(dataRuleDefinition.getTimestamp()));
      record.set(Field.create(map));
      return record;
   }

   public static Record createMetricJsonRecord(String sdcId, String masterSdcId, Map metadata, boolean isAggregated, boolean timeSeriesAnalysis, boolean lastRecord, String metricsJSONStr) {
      Record record = createRecord("MetricJsonString");
      Map map = new HashMap();
      map.put("timestamp", Field.create(System.currentTimeMillis()));
      map.put("sdcId", Field.create(sdcId));
      map.put("masterSdcId", Field.create(masterSdcId));
      map.put("isAggregated", Field.create(isAggregated));
      map.put("metadata", getMetadataField(metadata));
      map.put("timeSeriesAnalysis", Field.create(timeSeriesAnalysis));
      map.put("lastRecord", Field.create(lastRecord));
      map.put("MetricJsonString", Field.create(metricsJSONStr));
      record.set(Field.create(map));
      return record;
   }

   public static MetricsRuleDefinition getMetricRuleDefinition(Record record) {
      return new MetricsRuleDefinition(record.get("/ruleId").getValueAsString(), record.get("/alertText").getValueAsString(), record.get("/metricId").getValueAsString(), MetricType.valueOf(record.get("/metricType").getValueAsString()), MetricElement.valueOf(record.get("/metricElement").getValueAsString()), record.get("/condition").getValueAsString(), record.get("/sendMail").getValueAsBoolean(), record.get("/enabled").getValueAsBoolean(), record.get("/timestamp").getValueAsLong());
   }

   public static DataRuleDefinition getDataRuleDefinition(Record record) {
      return new DataRuleDefinition(record.get("/family").getValueAsString(), record.get("/ruleId").getValueAsString(), record.get("/label").getValueAsString(), record.get("/lane").getValueAsString(), record.get("/samplingPercentage").getValueAsDouble(), record.get("/samplingRecordsToRetain").getValueAsInteger(), record.get("/condition").getValueAsString(), record.get("/alertEnabled").getValueAsBoolean(), record.get("/alertText").getValueAsString(), ThresholdType.valueOf(record.get("/thresholdType").getValueAsString()), record.get("/thresholdValue").getValueAsString(), record.get("/minVolume").getValueAsLong(), record.get("/meterEnabled").getValueAsBoolean(), record.get("/sendMail").getValueAsBoolean(), record.get("/enabled").getValueAsBoolean(), record.get("/timestamp").getValueAsLong());
   }

   public static void enqueStatsRecord(Record record, BlockingQueue statsQueue, Configuration configuration) {
      boolean offered;
      try {
         offered = statsQueue.offer(record, (long)configuration.get("stats.queue.offer.max.wait.time.ms", 0), TimeUnit.MILLISECONDS);
      } catch (InterruptedException var5) {
         offered = false;
      }

      if (!offered) {
         LOG.error("Dropping Stats Aggregator Request records as stats aggregator queue is full. Please resize the stats aggregator queue.");
      }

   }

   public static Field getMetadataField(Map metadata) {
      if (metadata != null && !metadata.isEmpty()) {
         Map map = new HashMap(metadata.size());
         Iterator var2 = metadata.entrySet().iterator();

         while(var2.hasNext()) {
            Map.Entry e = (Map.Entry)var2.next();
            if (e.getValue() instanceof String) {
               map.put((String)e.getKey(), Field.create((String)e.getValue()));
            }
         }

         return Field.create(map);
      } else {
         return Field.create(Type.MAP, null);
      }
   }
}
