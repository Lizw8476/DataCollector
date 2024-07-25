package com.streamsets.pipeline.stage.processor.waitForPipelineCompletion;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamsets.datacollector.client.ApiClient;
import com.streamsets.datacollector.client.api.ManagerApi;
import com.streamsets.datacollector.client.api.StoreApi;
import com.streamsets.datacollector.client.api.SystemApi;
import com.streamsets.datacollector.client.model.MetricRegistryJson;
import com.streamsets.datacollector.client.model.PipelineStateJson;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.base.SingleLaneProcessor;
import com.streamsets.pipeline.lib.CommonUtil;
import com.streamsets.pipeline.lib.Constants;
import com.streamsets.pipeline.lib.startPipeline.Groups;
import com.streamsets.pipeline.lib.startPipeline.StartPipelineCommon;
import com.streamsets.pipeline.lib.startPipeline.StartPipelineErrors;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class WaitForPipelineCompletionProcessor extends SingleLaneProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(WaitForPipelineCompletionProcessor.class);
   private final ObjectMapper objectMapper = new ObjectMapper();
   private final WaitForPipelineCompletionConfig conf;
   private ErrorRecordHandler errorRecordHandler;
   public ManagerApi managerApi;
   public StoreApi storeApi;

   WaitForPipelineCompletionProcessor(WaitForPipelineCompletionConfig conf) {
      this.conf = conf;
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Processor.Context)this.getContext());
      if (this.conf.tlsConfig.isEnabled()) {
         this.conf.tlsConfig.init(this.getContext(), Groups.TLS.name(), "conf.tlsConfig.", issues);
      }

      if (issues.size() == 0) {
         try {
            ApiClient apiClient = StartPipelineCommon.getApiClient(this.conf.controlHubEnabled, this.conf.baseUrl, this.conf.username, this.conf.password, this.conf.controlHubUrl, this.conf.tlsConfig);
            SystemApi systemApi = new SystemApi(apiClient);
            systemApi.getServerTime();
            this.managerApi = new ManagerApi(apiClient);
            this.storeApi = new StoreApi(apiClient);
         } catch (Exception var4) {
            LOG.error(var4.getMessage(), var4);
            issues.add(((Processor.Context)this.getContext()).createConfigIssue(Groups.PIPELINE.getLabel(), "conf.baseUrl", StartPipelineErrors.START_PIPELINE_01, new Object[]{var4.getMessage(), var4}));
         }
      }

      return issues;
   }

   public void process(Batch batch, SingleLaneProcessor.SingleLaneBatchMaker batchMaker) throws StageException {
      List pipelineIdList = new ArrayList();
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
                  List pipelineIdsField = ((Field)taskValue.get("pipelineIds")).getValueAsList();
                  pipelineIdsField.forEach((j) -> {
                     pipelineIdList.add(j.getValueAsString());
                  });
               });
               if (outputOrchestratorTasks == null) {
                  outputOrchestratorTasks = orchestratorTasks;
               } else {
                  outputOrchestratorTasks.putAll(orchestratorTasks);
               }
            }
         } catch (OnRecordErrorException var11) {
            LOG.error(var11.toString(), var11);
            this.errorRecordHandler.onError(var11);
         }
      }

      if (firstRecord != null && outputOrchestratorTasks != null) {
         try {
            Map pipelineStatusMap = this.waitForPipelinesCompletion(pipelineIdList);
            outputOrchestratorTasks.forEach((taskName, taskField) -> {
               LinkedHashMap taskValue = taskField.getValueAsListMap();
               boolean taskSuccess = true;
               Field pipelineResultsField = (Field)taskValue.get("pipelineResults");
               if (pipelineResultsField != null) {
                  LinkedHashMap pipelineResults = pipelineResultsField.getValueAsListMap();
                  Iterator var8 = pipelineResults.entrySet().iterator();

                  while(var8.hasNext()) {
                     Map.Entry entry = (Map.Entry)var8.next();
                     String pipelineId = (String)entry.getKey();
                     Field pipelineStatusOutputField = (Field)entry.getValue();
                     LinkedHashMap startOutput = pipelineStatusOutputField.getValueAsListMap();
                     PipelineStateJson pipelineStateJson = (PipelineStateJson)pipelineStatusMap.get(pipelineId);
                     if (pipelineStateJson != null) {
                        boolean success = Constants.PIPELINE_SUCCESS_STATES.contains(pipelineStateJson.getStatus());
                        startOutput.put("finishedSuccessfully", Field.create(success));
                        startOutput.put("pipelineStatus", Field.create(pipelineStateJson.getStatus().toString()));
                        startOutput.put("pipelineStatusMessage", Field.create(pipelineStateJson.getMessage()));
                        MetricRegistryJson jobMetrics = StartPipelineCommon.getPipelineMetrics(this.objectMapper, pipelineStateJson);
                        startOutput.put("pipelineMetrics", CommonUtil.getMetricsField(jobMetrics));
                        taskSuccess &= success;
                     }
                  }
               }

               taskValue.put("success", Field.create(taskSuccess));
            });
            firstRecord.set("/orchestratorTasks", Field.createListMap(outputOrchestratorTasks));
            batchMaker.addRecord(firstRecord);
         } catch (Exception var10) {
            LOG.error(var10.toString(), var10);
            this.errorRecordHandler.onError(StartPipelineErrors.START_PIPELINE_06, new Object[]{var10.toString(), var10});
         }
      }

   }

   private Map waitForPipelinesCompletion(List pipelineIdList) throws Exception {
      while(true) {
         boolean allDone = true;
         Map statusMap = new HashMap();
         Iterator var4 = pipelineIdList.iterator();

         while(var4.hasNext()) {
            String pipelineId = (String)var4.next();
            PipelineStateJson pipelineStateJson = this.managerApi.getPipelineStatus(pipelineId, "0");
            statusMap.put(pipelineId, pipelineStateJson);
            if (!Constants.PIPELINE_SUCCESS_STATES.contains(pipelineStateJson.getStatus()) && !Constants.PIPELINE_ERROR_STATES.contains(pipelineStateJson.getStatus())) {
               allDone = false;
            }
         }

         if (allDone) {
            return statusMap;
         }

         ThreadUtil.sleep((long)this.conf.waitTime);
      }
   }
}
