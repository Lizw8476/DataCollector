package com.streamsets.pipeline.lib.startJob;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamsets.datacollector.client.model.MetricRegistryJson;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.CommonUtil;
import com.streamsets.pipeline.lib.Constants;
import com.streamsets.pipeline.lib.ControlHubApi;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StartJobSupplier implements Supplier {
   private static final Logger LOG = LoggerFactory.getLogger(StartJobSupplier.class);
   private final StartJobConfig conf;
   private final String baseUrl;
   private final String jobId;
   private final JobIdConfig jobIdConfig;
   private final Stage.Context context;
   private final ErrorRecordHandler errorRecordHandler;
   private final ObjectMapper objectMapper = new ObjectMapper();
   private Field responseField = null;
   ControlHubApi controlHubApi;

   public StartJobSupplier(StartJobConfig conf, String baseUrl, String jobId, JobIdConfig jobIdConfig, ErrorRecordHandler errorRecordHandler, Stage.Context context) {
      this.conf = conf;
      this.baseUrl = baseUrl;
      this.jobId = jobId;
      this.jobIdConfig = jobIdConfig;
      this.errorRecordHandler = errorRecordHandler;
      this.context = context;
      this.controlHubApi = new ControlHubApi(baseUrl, context, conf.controlHubConfig);
   }

   public Field get() {
      try {
         if (this.conf.resetOrigin) {
            this.resetOffset(this.jobId);
         }

         Map jobStatus = this.startJob();
         if (this.conf.runInBackground) {
            this.generateField(jobStatus);
         } else {
            this.waitForJobCompletion();
         }
      } catch (StageException var2) {
         LOG.error(var2.getMessage(), var2);
         this.errorRecordHandler.onError(var2.getErrorCode(), new Object[]{var2.getMessage(), var2});
      }

      return this.responseField;
   }

   private void waitForJobCompletion() {
      Map jobStatus;
      String status;
      do {
         ThreadUtil.sleep((long)this.conf.waitTime);
         jobStatus = this.getJobStatus(this.jobId);
         status = jobStatus.containsKey("status") ? (String)jobStatus.get("status") : null;
      } while(status == null || !Constants.JOB_SUCCESS_STATES.contains(status) && !Constants.JOB_ERROR_STATES.contains(status));

      this.generateField(jobStatus);
   }

   private void generateField(Map jobStatus) {
      String status = jobStatus.containsKey("status") ? (String)jobStatus.get("status") : null;
      String statusColor = jobStatus.containsKey("color") ? (String)jobStatus.get("color") : null;
      String errorMessage = jobStatus.containsKey("errorMessage") ? (String)jobStatus.get("errorMessage") : null;
      boolean success = ControlHubApi.determineJobSuccess(status, statusColor);
      LinkedHashMap startOutput = new LinkedHashMap();
      startOutput.put("jobId", Field.create(this.jobId));
      startOutput.put("startedSuccessfully", Field.create(true));
      if (!this.conf.runInBackground) {
         startOutput.put("finishedSuccessfully", Field.create(success));
         MetricRegistryJson jobMetrics = this.getJobMetrics(this.jobId);
         startOutput.put("jobMetrics", CommonUtil.getMetricsField(jobMetrics));
      }

      startOutput.put("jobStatus", Field.create(status));
      startOutput.put("jobStatusColor", Field.create(statusColor));
      startOutput.put("errorMessage", Field.create(errorMessage));
      this.responseField = Field.createListMap(startOutput);
   }

   private void resetOffset(String jobId) {
      this.controlHubApi.managedResetOffset(jobId);
   }

   private Map startJob() {
      Map runtimeParameters = null;
      if (StringUtils.isNotEmpty(this.jobIdConfig.runtimeParameters)) {
         try {
            runtimeParameters = (Map)this.objectMapper.readValue(this.jobIdConfig.runtimeParameters, Map.class);
         } catch (IOException var3) {
            throw new StageException(StartJobErrors.START_JOB_05, new Object[]{this.jobId, var3.toString(), var3});
         }
      }

      return this.controlHubApi.managedStartJob(this.jobId, runtimeParameters);
   }

   private Map getJobStatus(String jobId) {
      return this.controlHubApi.managedGetJobStatus(jobId);
   }

   public MetricRegistryJson getJobMetrics(String jobId) {
      return this.controlHubApi.managedGetJobMetrics(jobId);
   }
}
