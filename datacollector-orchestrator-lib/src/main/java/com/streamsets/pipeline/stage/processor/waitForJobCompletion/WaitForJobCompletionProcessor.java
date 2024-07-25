package com.streamsets.pipeline.stage.processor.waitForJobCompletion;

import com.streamsets.datacollector.client.model.MetricRegistryJson;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.lib.CommonUtil;
import com.streamsets.pipeline.lib.ControlHubApi;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WaitForJobCompletionProcessor extends SingleLaneProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(WaitForJobCompletionProcessor.class);
   private final WaitForJobCompletionConfig conf;
   private ErrorRecordHandler errorRecordHandler;
   private String baseUrl;

   WaitForJobCompletionProcessor(WaitForJobCompletionConfig conf) {
      this.conf = conf;
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
      if (this.conf.controlHubConfig.init(this.getContext(), issues)) {
         this.baseUrl = this.conf.controlHubConfig.getResolvedUrl();
      }

      return issues;
   }

   public void process(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      List jobIdList = new ArrayList();
      LinkedHashMap outputOrchestratorTasks = null;
      Record firstRecord = null;
      Iterator it = batch.getRecords();

      while(it.hasNext()) {
         Record record = (Record)it.next();
         if (firstRecord == null) {
            firstRecord = record;
         }

         try {
            Field orchestratorTasksField = record.get("/orchestratorTasks");
            if (orchestratorTasksField != null) {
               LinkedHashMap orchestratorTasks = orchestratorTasksField.getValueAsListMap();
               orchestratorTasks.forEach((taskName, taskField) -> {
                  LinkedHashMap taskValue = taskField.getValueAsListMap();
                  List jobIdsField = ((Field)taskValue.get("jobIds")).getValueAsList();
                  jobIdsField.forEach((j) -> {
                     jobIdList.add(j.getValueAsString());
                  });
               });
               if (outputOrchestratorTasks == null) {
                  outputOrchestratorTasks = orchestratorTasks;
               } else {
                  outputOrchestratorTasks.putAll(orchestratorTasks);
               }
            }
         } catch (OnRecordErrorException var10) {
            LOG.error(var10.toString(), var10);
            this.errorRecordHandler.onError(var10);
         }
      }

      if (firstRecord != null && outputOrchestratorTasks != null) {
         List jobStatusList = this.waitForJobCompletion(jobIdList);
         Map jobStatusMap = (Map)jobStatusList.stream().collect(Collectors.toMap((m) -> {
            return (String)m.get("jobId");
         }, (m) -> {
            return m;
         }));
         outputOrchestratorTasks.forEach((taskName, taskField) -> {
            LinkedHashMap taskValue = taskField.getValueAsListMap();
            boolean taskSuccess = true;
            Field jobResultsField = (Field)taskValue.get("jobResults");
            if (jobResultsField != null) {
               LinkedHashMap jobResults = jobResultsField.getValueAsListMap();
               Iterator var8 = jobResults.entrySet().iterator();

               while(var8.hasNext()) {
                  Map.Entry entry = (Map.Entry)var8.next();
                  String jobId = (String)entry.getKey();
                  Field jobStatusOutputField = (Field)entry.getValue();
                  LinkedHashMap startOutput = jobStatusOutputField.getValueAsListMap();
                  Map jobStatus = (Map)jobStatusMap.get(jobId);
                  if (jobStatus != null) {
                     String status = jobStatus.containsKey("status") ? (String)jobStatus.get("status") : null;
                     String statusColor = jobStatus.containsKey("color") ? (String)jobStatus.get("color") : null;
                     String errorMessage = jobStatus.containsKey("errorMessage") ? (String)jobStatus.get("errorMessage") : null;
                     boolean success = ControlHubApi.determineJobSuccess(status, statusColor);
                     startOutput.put("finishedSuccessfully", Field.create(success));
                     startOutput.put("jobStatus", Field.create(status));
                     startOutput.put("jobStatusColor", Field.create(statusColor));
                     startOutput.put("errorMessage", Field.create(errorMessage));
                     MetricRegistryJson jobMetrics = this.getJobMetrics(jobId);
                     startOutput.put("jobMetrics", CommonUtil.getMetricsField(jobMetrics));
                     taskSuccess &= success;
                  }
               }
            }

            taskValue.put("success", Field.create(taskSuccess));
         });
         firstRecord.set("/orchestratorTasks", Field.createListMap(outputOrchestratorTasks));
         batchMaker.addRecord(firstRecord);
      }

   }

   private List waitForJobCompletion(List jobIdList) throws StageException {
      ControlHubApi controlHubApi = new ControlHubApi(this.baseUrl, this.getContext(), this.conf.controlHubConfig);
      return controlHubApi.managedWaitForJobCompletion(jobIdList, (long)this.conf.waitTime);
   }

   public MetricRegistryJson getJobMetrics(String jobId) throws StageException {
      ControlHubApi controlHubApi = new ControlHubApi(this.baseUrl, this.getContext(), this.conf.controlHubConfig);
      return controlHubApi.managedGetJobMetrics(jobId);
   }
}
