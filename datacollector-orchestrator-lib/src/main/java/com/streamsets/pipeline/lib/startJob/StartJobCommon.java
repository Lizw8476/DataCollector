package com.streamsets.pipeline.lib.startJob;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.util.Version;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.ControlHubApi;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.stream.Collectors;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StartJobCommon {
   private static final Logger LOG = LoggerFactory.getLogger(StartJobCommon.class);
   private final StartJobConfig conf;
   private Stage.Context context;
   private ErrorRecordHandler errorRecordHandler;
   private String resolvedBaseUrl;
   private ELVars jobIdConfigVars;
   private ELEval jobIdEval;
   private ELEval runtimeParametersEval;
   private ControlHubApi controlHubApi;

   public StartJobCommon(StartJobConfig conf) {
      this.conf = conf;
   }

   public List init(List issues, ErrorRecordHandler errorRecordHandler, Stage.Context context) {
      this.context = context;
      this.errorRecordHandler = errorRecordHandler;
      this.jobIdConfigVars = context.createELVars();
      this.jobIdEval = context.createELEval("jobId");
      this.runtimeParametersEval = context.createELEval("runtimeParameters");
      if (this.conf.controlHubConfig.connection.tlsConfig.isEnabled()) {
         this.conf.controlHubConfig.connection.tlsConfig.init(context, com.streamsets.pipeline.lib.startPipeline.Groups.TLS.name(), "conf.tlsConfig.", issues);
      }

      if (!this.conf.jobTemplate && CollectionUtils.isNotEmpty(this.conf.jobIdConfigList)) {
         int index = 1;

         for(Iterator var5 = this.conf.jobIdConfigList.iterator(); var5.hasNext(); ++index) {
            JobIdConfig jobIdConfig = (JobIdConfig)var5.next();
            if (StringUtils.isEmpty(jobIdConfig.jobId)) {
               Stage.ConfigIssue issue = context.createConfigIssue(Groups.JOB.name(), "conf.jobIdConfigList", StartJobErrors.START_JOB_06, new Object[]{index});
               issues.add(issue);
               break;
            }
         }
      }

      this.conf.controlHubConfig.init(context, issues);
      if (issues.isEmpty()) {
         this.resolvedBaseUrl = this.conf.controlHubConfig.getResolvedUrl();
      }

      this.controlHubApi = new ControlHubApi(this.resolvedBaseUrl, context, this.conf.controlHubConfig);
      return issues;
   }

   public Version getSCHVersion() {
      return this.controlHubApi.managedGetSCHVersion();
   }

   public void validateSearchModes(List issues, List jobIdConfigList) {
      this.controlHubApi.validateSearchModes(issues, jobIdConfigList);
   }

   public List getStartJobFutures(Executor executor, Record record) {
      List startJobFutures = new ArrayList();
      if (this.conf.jobTemplate) {
         if (record != null) {
            RecordEL.setRecordInContext(this.jobIdConfigVars, record);
         }

         TimeNowEL.setTimeNowInContext(this.jobIdConfigVars, new Date());
         String templateJobId = (String)this.jobIdEval.eval(this.jobIdConfigVars, this.conf.templateJobId, String.class);
         String runtimeParametersList = (String)this.runtimeParametersEval.eval(this.jobIdConfigVars, this.conf.runtimeParametersList, String.class);
         CompletableFuture future = CompletableFuture.supplyAsync(new StartJobTemplateSupplier(this.conf, this.resolvedBaseUrl, templateJobId, runtimeParametersList, this.errorRecordHandler, this.context), executor);
         startJobFutures.add(future);
      } else {
         LinkedHashMap jobs = new LinkedHashMap();
         Iterator var12 = this.conf.jobIdConfigList.iterator();

         while(var12.hasNext()) {
            JobIdConfig jobIdConfig = (JobIdConfig)var12.next();
            JobIdConfig resolvedJobIdConfig = new JobIdConfig();
            resolvedJobIdConfig.jobIdType = jobIdConfig.jobIdType;
            resolvedJobIdConfig.searchMode = jobIdConfig.searchMode;
            if (record != null) {
               RecordEL.setRecordInContext(this.jobIdConfigVars, record);
            }

            TimeNowEL.setTimeNowInContext(this.jobIdConfigVars, new Date());
            resolvedJobIdConfig.jobId = (String)this.jobIdEval.eval(this.jobIdConfigVars, jobIdConfig.jobId, String.class);
            resolvedJobIdConfig.runtimeParameters = (String)this.runtimeParametersEval.eval(this.jobIdConfigVars, jobIdConfig.propagateRuntimeParameters ? jobIdConfig.runtimeParameters : "", String.class);
            List jobIdList = this.getJobIds(resolvedJobIdConfig);
            Iterator var9 = jobIdList.iterator();

            while(var9.hasNext()) {
               String jobId = (String)var9.next();
               if (!jobs.containsKey(jobId)) {
                  jobs.put(jobId, resolvedJobIdConfig);
               } else {
                  LOG.warn("Job {} already found matching previous criteria", jobIdConfig.jobId);
               }
            }
         }

         jobs.forEach((jobIdx, resolvedJobIdConfigx) -> {
            CompletableFuture future = CompletableFuture.supplyAsync(new StartJobSupplier(this.conf, this.resolvedBaseUrl, jobIdx, resolvedJobIdConfigx, this.errorRecordHandler, this.context), executor);
            startJobFutures.add(future);
         });
      }

      return startJobFutures;
   }

   public LinkedHashMap startJobInParallel(List startJobFutures) throws ExecutionException, InterruptedException {
      CompletableFuture allFutures = CompletableFuture.allOf((CompletableFuture[])startJobFutures.toArray(new CompletableFuture[0]));
      CompletableFuture completableFuture = allFutures.thenApply((v) -> {
         LinkedHashMap jobResults = new LinkedHashMap();
         List jobIds = new ArrayList();
         boolean success = true;
         Iterator var6 = startJobFutures.iterator();

         while(var6.hasNext()) {
            CompletableFuture future = (CompletableFuture)var6.next();

            try {
               Field startJobOutputField = (Field)future.get();
               if (startJobOutputField != null) {
                  LinkedHashMap fields = startJobOutputField.getValueAsListMap();
                  Field templateJobInstances = (Field)fields.get("templateJobInstances");
                  if (templateJobInstances != null) {
                     List templateJobInstanceIdsList = templateJobInstances.getValueAsList();
                     Iterator var20 = templateJobInstanceIdsList.iterator();

                     while(var20.hasNext()) {
                        Field templateJobInstanceField = (Field)var20.next();
                        LinkedHashMap templateJobInstanceFieldValue = templateJobInstanceField.getValueAsListMap();
                        Field jobIdFieldx = (Field)templateJobInstanceFieldValue.get("jobId");
                        if (jobIdFieldx != null) {
                           jobIds.add(Field.create(jobIdFieldx.getValueAsString()));
                           jobResults.put(jobIdFieldx.getValueAsString(), templateJobInstanceField);
                        }

                        if (!this.conf.runInBackground) {
                           Field finishedSuccessfullyx = (Field)templateJobInstanceFieldValue.get("finishedSuccessfully");
                           if (finishedSuccessfullyx != null) {
                              success &= finishedSuccessfullyx.getValueAsBoolean();
                           }
                        }
                     }
                  } else {
                     Field jobIdField = (Field)fields.get("jobId");
                     if (jobIdField != null) {
                        jobIds.add(Field.create(jobIdField.getValueAsString()));
                        jobResults.put(jobIdField.getValueAsString(), startJobOutputField);
                     }

                     if (!this.conf.runInBackground) {
                        Field finishedSuccessfully = (Field)fields.get("finishedSuccessfully");
                        if (finishedSuccessfully != null) {
                           success &= finishedSuccessfully.getValueAsBoolean();
                        }
                     }
                  }
               } else {
                  success = false;
               }
            } catch (Exception var17) {
               LOG.error(var17.toString(), var17);
               this.errorRecordHandler.onError(StartJobErrors.START_JOB_08, new Object[]{var17.toString(), var17});
            }
         }

         LinkedHashMap outputField = new LinkedHashMap();
         outputField.put("jobIds", Field.create(jobIds));
         outputField.put("jobResults", Field.createListMap(jobResults));
         if (!this.conf.runInBackground) {
            outputField.put("success", Field.create(success));
         }

         return outputField;
      });
      return (LinkedHashMap)completableFuture.get();
   }

   private List getJobIds(JobIdConfig jobIdConfig) {
      Object jobsIds;
      switch (jobIdConfig.jobIdType) {
         case ID:
            jobsIds = Collections.singletonList(jobIdConfig.jobId);
            break;
         case NAME:
            List jobs = this.controlHubApi.managedGetJobs(jobIdConfig.jobId, jobIdConfig.searchMode);
            jobsIds = this.getJobIdsFromMap(jobIdConfig.jobId, jobs);
            break;
         default:
            jobsIds = new LinkedList();
      }

      return (List)jobsIds;
   }

   @VisibleForTesting
   List getJobIdsFromMap(String jobName, List jobs) {
      if (jobs.isEmpty()) {
         throw new StageException(StartJobErrors.START_JOB_10, new Object[]{jobName});
      } else {
         List jobIds = (List)jobs.stream().map((x) -> {
            return (String)x.get("id");
         }).collect(Collectors.toList());
         return jobIds;
      }
   }
}
