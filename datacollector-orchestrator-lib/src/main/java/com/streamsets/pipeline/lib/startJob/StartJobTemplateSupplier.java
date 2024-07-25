package com.streamsets.pipeline.lib.startJob;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.client.model.MetricRegistryJson;
import com.streamsets.datacollector.util.Version;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.CommonUtil;
import com.streamsets.pipeline.lib.ControlHubApi;
import com.streamsets.pipeline.lib.utility.PlatformUtils;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StartJobTemplateSupplier implements Supplier {
   private static final Logger LOG = LoggerFactory.getLogger(StartJobTemplateSupplier.class);
   private final StartJobConfig conf;
   private final String templateJobId;
   private final String runtimeParametersList;
   private final ErrorRecordHandler errorRecordHandler;
   private final ObjectMapper objectMapper = new ObjectMapper();
   private Field responseField = null;
   ControlHubApi controlHubApi;

   public StartJobTemplateSupplier(StartJobConfig conf, String baseUrl, String templateJobId, String runtimeParametersList, ErrorRecordHandler errorRecordHandler, Stage.Context context) {
      this.conf = conf;
      this.templateJobId = templateJobId;
      this.runtimeParametersList = runtimeParametersList;
      this.errorRecordHandler = errorRecordHandler;
      this.controlHubApi = new ControlHubApi(baseUrl, context, conf.controlHubConfig);
   }

   public Field get() {
      try {
         List jobStatusList = this.startJobTemplate();
         List jobInstancesIdList = (List)jobStatusList.stream().map((j) -> {
            return (String)j.get("jobId");
         }).collect(Collectors.toList());
         if (!this.conf.runInBackground) {
            jobStatusList = this.waitForJobCompletion(jobInstancesIdList);
         }

         this.generateField(jobStatusList);
      } catch (StageException var3) {
         LOG.error(var3.getMessage(), var3);
         this.errorRecordHandler.onError(var3.getErrorCode(), new Object[]{var3.getMessage(), var3});
      }

      return this.responseField;
   }

   @VisibleForTesting
   List startJobTemplate() throws OnRecordErrorException {
      List runtimeParametersList = null;
      if (StringUtils.isNotEmpty(this.runtimeParametersList)) {
         try {
            runtimeParametersList = (List)this.objectMapper.readValue(this.runtimeParametersList, List.class);
         } catch (IOException var6) {
            throw new StageException(StartJobErrors.START_JOB_05, new Object[]{this.templateJobId, var6.toString(), var6});
         }
      }

      if (runtimeParametersList == null) {
         runtimeParametersList = new ArrayList();
      }

      Map jobTemplateCreationInfo = new HashMap();
      jobTemplateCreationInfo.put("namePostfixType", this.conf.instanceNameSuffix);
      jobTemplateCreationInfo.put("paramName", this.conf.parameterName);
      jobTemplateCreationInfo.put("runtimeParametersList", runtimeParametersList);
      Version schVersion = this.getSchVersion();

      try {
         if ((new Version("4.0.0")).isLessOrEqualTo(schVersion)) {
            jobTemplateCreationInfo.put("deleteAfterCompletion", this.conf.deleteAfterCompletion);
            jobTemplateCreationInfo.put("attachToTemplate", this.conf.attachToTemplate);
         }
      } catch (StageException var5) {
         LOG.error(var5.getMessage(), var5);
         this.errorRecordHandler.onError(var5.getErrorCode(), new Object[]{var5.getMessage(), var5});
      }

      Map queryParams = new HashMap();
      if (PlatformUtils.isPlatform(schVersion)) {
         queryParams.put("inheritPermissions", this.conf.jobInheritPermissions);
         return this.controlHubApi.managedStartJobTemplateAsync(this.templateJobId, queryParams, jobTemplateCreationInfo, this.conf);
      } else {
         return this.controlHubApi.managedStartJobTemplate(this.templateJobId, jobTemplateCreationInfo);
      }
   }

   private void generateField(List jobStatusList) {
      LinkedHashMap jobTemplateOutput = new LinkedHashMap();
      List templateJobInstances = new ArrayList();
      boolean jobTemplateSuccess = true;

      boolean success;
      for(Iterator var5 = jobStatusList.iterator(); var5.hasNext(); jobTemplateSuccess &= success) {
         Map jobStatus = (Map)var5.next();
         String status = jobStatus.containsKey("status") ? (String)jobStatus.get("status") : null;
         String statusColor = jobStatus.containsKey("color") ? (String)jobStatus.get("color") : null;
         String errorMessage = jobStatus.containsKey("errorMessage") ? (String)jobStatus.get("errorMessage") : null;
         String jobId = (String)jobStatus.get("jobId");
         success = ControlHubApi.determineJobSuccess(status, statusColor);
         LinkedHashMap startOutput = new LinkedHashMap();
         startOutput.put("jobId", Field.create(jobId));
         startOutput.put("startedSuccessfully", Field.create(true));
         if (!this.conf.runInBackground) {
            startOutput.put("finishedSuccessfully", Field.create(success));
            MetricRegistryJson jobMetrics = this.getJobMetrics(jobId);
            startOutput.put("jobMetrics", CommonUtil.getMetricsField(jobMetrics));
         }

         startOutput.put("jobStatus", Field.create(status));
         startOutput.put("jobStatusColor", Field.create(statusColor));
         startOutput.put("errorMessage", Field.create(errorMessage));
         templateJobInstances.add(Field.createListMap(startOutput));
      }

      jobTemplateOutput.put("templateJobId", Field.create(this.templateJobId));
      jobTemplateOutput.put("templateJobInstances", Field.create(templateJobInstances));
      jobTemplateOutput.put("startedSuccessfully", Field.create(true));
      if (!this.conf.runInBackground) {
         jobTemplateOutput.put("finishedSuccessfully", Field.create(jobTemplateSuccess));
      }

      this.responseField = Field.createListMap(jobTemplateOutput);
   }

   private List waitForJobCompletion(List jobIdList) {
      return this.controlHubApi.managedWaitForJobCompletion(jobIdList, (long)this.conf.waitTime);
   }

   public MetricRegistryJson getJobMetrics(String jobId) {
      return this.controlHubApi.managedGetJobMetrics(jobId);
   }

   @VisibleForTesting
   Version getSchVersion() throws StageException {
      return this.controlHubApi.managedGetSCHVersion();
   }
}
