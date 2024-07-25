package com.streamsets.pipeline.lib;

import com.streamsets.datacollector.client.model.MetricRegistryJson;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.Field.Type;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

public class CommonUtil {
   private static final String PIPELINE_PREFIX = "pipeline.";
   private static final String STAGE_PREFIX = "stage.";
   private static final String INPUT_RECORDS = ".inputRecords.";
   private static final String OUTPUT_RECORDS = ".outputRecords.";
   private static final String ERROR_RECORDS = ".errorRecords.";
   private static final String STAGE_ERRORS = ".stageErrors.";
   private static final String BATCH_INPUT_RECORDS = ".batchInputRecords.";
   private static final String BATCH_OUTPUT_RECORDS = ".batchOutputRecords.";
   private static final String BATCH_ERROR_RECORDS = ".batchErrorRecords.";
   private static final String BATCH_ERROR_MESSAGES = ".batchErrorMessages.";
   private static final String DOT_REGEX = "\\.";

   public static Record createOrchestratorTaskRecord(Record record, Stage.Context context, String taskName, LinkedHashMap outputField) {
      LinkedHashMap orchestratorTasks;
      if (record == null) {
         record = context.createRecord("orchestrator");
         LinkedHashMap orchestratorTasks = new LinkedHashMap();
         orchestratorTasks.put(taskName, Field.createListMap(outputField));
         orchestratorTasks = new LinkedHashMap();
         orchestratorTasks.put("orchestratorTasks", Field.createListMap(orchestratorTasks));
         record.set(Field.createListMap(orchestratorTasks));
      } else {
         Field orchestratorTasksField = record.get("/orchestratorTasks");
         if (orchestratorTasksField == null) {
            orchestratorTasksField = Field.createListMap(new LinkedHashMap());
            Field rootField = record.get();
            LinkedHashMap newRootField;
            if (rootField.getType() == Type.LIST_MAP) {
               newRootField = rootField.getValueAsListMap();
               newRootField.put("orchestratorTasks", orchestratorTasksField);
            } else if (rootField.getType() == Type.MAP) {
               Map currentField = rootField.getValueAsMap();
               currentField.put("orchestratorTasks", orchestratorTasksField);
            } else {
               newRootField = new LinkedHashMap();
               newRootField.put("orchestratorTasks", orchestratorTasksField);
               record.set(Field.createListMap(newRootField));
            }
         }

         orchestratorTasks = orchestratorTasksField.getValueAsListMap();
         orchestratorTasks.put(taskName, Field.createListMap(outputField));
      }

      return record;
   }

   public static Field getMetricsField(MetricRegistryJson metricRegistry) {
      LinkedHashMap metricsField = new LinkedHashMap();
      if (metricRegistry != null) {
         Map pipelineMetrics = new HashMap();
         Map stageMetricsMap = new HashMap();
         metricRegistry.getCounters().forEach((metricKey, counter) -> {
            Map field = null;
            if (metricKey.startsWith("pipeline.")) {
               field = pipelineMetrics;
            } else if (metricKey.startsWith("stage.")) {
               String stageId = metricKey.split("\\.")[1];
               stageMetricsMap.computeIfAbsent(stageId, (id) -> {
                  return new HashMap();
               });
               field = (Map)stageMetricsMap.get(stageId);
            }

            if (field != null) {
               if (!metricKey.contains(".inputRecords.") && !metricKey.contains(".batchInputRecords.")) {
                  if (!metricKey.contains(".outputRecords.") && !metricKey.contains(".batchOutputRecords.")) {
                     if (!metricKey.contains(".errorRecords.") && !metricKey.contains(".batchErrorRecords.")) {
                        if (metricKey.contains(".stageErrors.") || metricKey.contains(".batchErrorMessages.")) {
                           field.put("errorMessages", Field.create(counter.getCount()));
                        }
                     } else {
                        field.put("errorRecords", Field.create(counter.getCount()));
                     }
                  } else {
                     field.put("outputRecords", Field.create(counter.getCount()));
                  }
               } else {
                  field.put("inputRecords", Field.create(counter.getCount()));
               }
            }

         });
         metricsField.put("pipeline", Field.create(pipelineMetrics));
         Map stageMetricsFieldMap = new HashMap();
         stageMetricsMap.forEach((k, v) -> {
            stageMetricsFieldMap.put(k, Field.create(v));
         });
         metricsField.put("stages", Field.create(stageMetricsFieldMap));
      }

      return Field.create(metricsField);
   }
}
