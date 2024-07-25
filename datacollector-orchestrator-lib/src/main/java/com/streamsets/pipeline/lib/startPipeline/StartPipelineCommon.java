package com.streamsets.pipeline.lib.startPipeline;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamsets.datacollector.client.ApiClient;
import com.streamsets.datacollector.client.api.ManagerApi;
import com.streamsets.datacollector.client.api.StoreApi;
import com.streamsets.datacollector.client.api.SystemApi;
import com.streamsets.datacollector.client.model.MetricRegistryJson;
import com.streamsets.datacollector.client.model.PipelineStateJson;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.tls.TlsConfigBean;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StartPipelineCommon {
   private static final Logger LOG = LoggerFactory.getLogger(StartPipelineCommon.class);
   public static final String SSL_CONFIG_PREFIX = "conf.tlsConfig.";
   public ManagerApi managerApi;
   public StoreApi storeApi;
   private final StartPipelineConfig conf;
   private ELVars pipelineIdConfigVars;
   private ELEval pipelineIdEval;
   private ELEval runtimeParametersEval;
   private DefaultErrorRecordHandler errorRecordHandler;

   public StartPipelineCommon(StartPipelineConfig conf) {
      this.conf = conf;
   }

   public List init(List issues, DefaultErrorRecordHandler errorRecordHandler, Stage.Context context) {
      this.errorRecordHandler = errorRecordHandler;
      this.pipelineIdConfigVars = context.createELVars();
      this.pipelineIdEval = context.createELEval("pipelineId");
      this.runtimeParametersEval = context.createELEval("runtimeParameters");
      if (this.conf.tlsConfig.isEnabled()) {
         this.conf.tlsConfig.init(context, Groups.TLS.name(), "conf.tlsConfig.", issues);
      }

      if (CollectionUtils.isNotEmpty(this.conf.pipelineIdConfigList)) {
         int index = 1;

         for(Iterator var5 = this.conf.pipelineIdConfigList.iterator(); var5.hasNext(); ++index) {
            PipelineIdConfig pipelineIdConfig = (PipelineIdConfig)var5.next();
            if (StringUtils.isEmpty(pipelineIdConfig.pipelineId)) {
               Stage.ConfigIssue issue = context.createConfigIssue(Groups.PIPELINE.name(), "conf.pipelineIdConfigList", StartPipelineErrors.START_PIPELINE_03, new Object[]{index});
               issues.add(issue);
               break;
            }
         }
      }

      if (issues.size() == 0) {
         try {
            ApiClient apiClient = getApiClient(this.conf.controlHubEnabled, this.conf.baseUrl, this.conf.username, this.conf.password, this.conf.controlHubUrl, this.conf.tlsConfig);
            SystemApi systemApi = new SystemApi(apiClient);
            systemApi.getServerTime();
            this.managerApi = new ManagerApi(apiClient);
            this.storeApi = new StoreApi(apiClient);
         } catch (Exception var8) {
            LOG.error(var8.getMessage(), var8);
            issues.add(context.createConfigIssue(Groups.PIPELINE.getLabel(), "conf.baseUrl", StartPipelineErrors.START_PIPELINE_01, new Object[]{var8.getMessage(), var8}));
         }
      }

      return issues;
   }

   public static ApiClient getApiClient(boolean controlHubEnabled, String baseUrl, CredentialValue username, CredentialValue password, String controlHubUrl, TlsConfigBean tlsConfig) {
      String authType = "form";
      if (controlHubEnabled) {
         authType = "dpm";
      }

      ApiClient apiClient = new ApiClient(authType);
      apiClient.setUserAgent("Start Pipeline Processor");
      apiClient.setBasePath(baseUrl + "/rest");
      apiClient.setUsername(username.get());
      apiClient.setPassword(password.get());
      apiClient.setDPMBaseURL(controlHubUrl);
      apiClient.setSslContext(tlsConfig.getSslContext());
      return apiClient;
   }

   public StartPipelineSupplier getStartPipelineSupplier(PipelineIdConfig pipelineIdConfig, Record record) {
      PipelineIdConfig resolvedPipelineIdConfig = new PipelineIdConfig();
      resolvedPipelineIdConfig.pipelineIdType = pipelineIdConfig.pipelineIdType;
      if (record != null) {
         RecordEL.setRecordInContext(this.pipelineIdConfigVars, record);
      }

      TimeNowEL.setTimeNowInContext(this.pipelineIdConfigVars, new Date());
      resolvedPipelineIdConfig.pipelineId = (String)this.pipelineIdEval.eval(this.pipelineIdConfigVars, pipelineIdConfig.pipelineId, String.class);
      resolvedPipelineIdConfig.runtimeParameters = (String)this.runtimeParametersEval.eval(this.pipelineIdConfigVars, pipelineIdConfig.propagateRuntimeParameters ? pipelineIdConfig.runtimeParameters : "", String.class);
      return new StartPipelineSupplier(this.managerApi, this.storeApi, this.conf, resolvedPipelineIdConfig, this.errorRecordHandler);
   }

   public LinkedHashMap startPipelineInParallel(List startPipelineFutures) throws ExecutionException, InterruptedException {
      CompletableFuture allFutures = CompletableFuture.allOf((CompletableFuture[])startPipelineFutures.toArray(new CompletableFuture[0]));
      CompletableFuture completableFuture = allFutures.thenApply((v) -> {
         LinkedHashMap pipelineResults = new LinkedHashMap();
         List pipelineIds = new ArrayList();
         boolean success = true;
         Iterator var6 = startPipelineFutures.iterator();

         while(var6.hasNext()) {
            CompletableFuture future = (CompletableFuture)var6.next();

            try {
               Field startPipelineOutputField = (Field)future.get();
               if (startPipelineOutputField != null) {
                  LinkedHashMap fields = startPipelineOutputField.getValueAsListMap();
                  Field pipelineIdField = (Field)fields.get("pipelineId");
                  if (pipelineIdField != null) {
                     pipelineIds.add(Field.create(pipelineIdField.getValueAsString()));
                     pipelineResults.put(pipelineIdField.getValueAsString(), startPipelineOutputField);
                  }

                  if (!this.conf.runInBackground) {
                     Field finishedSuccessfully = (Field)fields.get("finishedSuccessfully");
                     if (finishedSuccessfully != null) {
                        success &= finishedSuccessfully.getValueAsBoolean();
                     }
                  }
               } else {
                  success = false;
               }
            } catch (Exception var12) {
               LOG.error(var12.toString(), var12);
               this.errorRecordHandler.onError(StartPipelineErrors.START_PIPELINE_04, new Object[]{var12.toString(), var12});
            }
         }

         LinkedHashMap outputField = new LinkedHashMap();
         outputField.put("pipelineIds", Field.create(pipelineIds));
         outputField.put("pipelineResults", Field.createListMap(pipelineResults));
         if (!this.conf.runInBackground) {
            outputField.put("success", Field.create(success));
         }

         return outputField;
      });
      return (LinkedHashMap)completableFuture.get();
   }

   public static MetricRegistryJson getPipelineMetrics(ObjectMapper objectMapper, PipelineStateJson pipelineStateJson) {
      if (StringUtils.isNotEmpty(pipelineStateJson.getMetrics())) {
         try {
            return (MetricRegistryJson)objectMapper.readValue(pipelineStateJson.getMetrics(), MetricRegistryJson.class);
         } catch (IOException var3) {
            LOG.warn("Error while serializing pipeline metrics JSON string: , {}", var3.toString(), var3);
         }
      }

      return null;
   }
}
