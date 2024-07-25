package com.streamsets.pipeline.lib.startPipeline;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamsets.datacollector.client.api.ManagerApi;
import com.streamsets.datacollector.client.api.StoreApi;
import com.streamsets.datacollector.client.model.MetricRegistryJson;
import com.streamsets.datacollector.client.model.Order;
import com.streamsets.datacollector.client.model.PipelineConfigurationJson;
import com.streamsets.datacollector.client.model.PipelineInfoJson;
import com.streamsets.datacollector.client.model.PipelineOrderByFields;
import com.streamsets.datacollector.client.model.PipelineStateJson;
import com.streamsets.datacollector.client.model.SourceOffsetJson;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.CommonUtil;
import com.streamsets.pipeline.lib.Constants;
import com.streamsets.pipeline.lib.util.ThreadUtil;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StartPipelineSupplier implements Supplier {
   private static final Logger LOG = LoggerFactory.getLogger(StartPipelineSupplier.class);
   private final StartPipelineConfig conf;
   private final PipelineIdConfig pipelineIdConfig;
   private final StoreApi storeApi;
   private final ManagerApi managerApi;
   private final ErrorRecordHandler errorRecordHandler;
   private final ObjectMapper objectMapper = new ObjectMapper();
   private Field responseField = null;
   private PipelineConfigurationJson pipelineConfiguration = null;

   public StartPipelineSupplier(ManagerApi managerApi, StoreApi storeApi, StartPipelineConfig conf, PipelineIdConfig pipelineIdConfig, ErrorRecordHandler errorRecordHandler) {
      this.managerApi = managerApi;
      this.storeApi = storeApi;
      this.conf = conf;
      this.pipelineIdConfig = pipelineIdConfig;
      this.errorRecordHandler = errorRecordHandler;
   }

   public Field get() {
      try {
         if (this.pipelineIdConfig.pipelineIdType.equals(PipelineIdType.TITLE)) {
            List pipelines = this.storeApi.getPipelines(this.pipelineIdConfig.pipelineId, null, 0, 2, null, null, false);
            if (pipelines.size() != 1) {
               throw new StageException(StartPipelineErrors.START_PIPELINE_05, new Object[]{this.pipelineIdConfig.pipelineId, pipelines.size()});
            }

            this.pipelineIdConfig.pipelineId = ((PipelineInfoJson)pipelines.get(0)).getPipelineId();
         }

         this.pipelineConfiguration = this.storeApi.getPipelineInfo(this.pipelineIdConfig.pipelineId, "0", null, false);
         if (this.conf.resetOrigin) {
            this.managerApi.resetOffset(this.pipelineIdConfig.pipelineId, "0");
         }

         Map runtimeParameters = null;
         if (StringUtils.isNotEmpty(this.pipelineIdConfig.runtimeParameters)) {
            runtimeParameters = (Map)this.objectMapper.readValue(this.pipelineIdConfig.runtimeParameters, Map.class);
         }

         PipelineStateJson pipelineStateJson = this.managerApi.startPipeline(this.pipelineIdConfig.pipelineId, "0", runtimeParameters);
         if (this.conf.runInBackground) {
            this.generateField(pipelineStateJson);
         } else {
            this.waitForPipelineCompletion();
         }
      } catch (Exception var3) {
         LOG.error(var3.toString(), var3);
         this.errorRecordHandler.onError(StartPipelineErrors.START_PIPELINE_04, new Object[]{var3.toString(), var3});
      }

      return this.responseField;
   }

   private void waitForPipelineCompletion() throws Exception {
      while(true) {
         PipelineStateJson pipelineStateJson = this.managerApi.getPipelineStatus(this.pipelineIdConfig.pipelineId, "0");
         if (Constants.PIPELINE_SUCCESS_STATES.contains(pipelineStateJson.getStatus()) || Constants.PIPELINE_ERROR_STATES.contains(pipelineStateJson.getStatus())) {
            this.generateField(pipelineStateJson);
            return;
         }

         ThreadUtil.sleep((long)this.conf.waitTime);
      }
   }

   private void generateField(PipelineStateJson pipelineStateJson) throws Exception {
      LinkedHashMap startOutput = new LinkedHashMap();
      startOutput.put("pipelineId", Field.create(this.pipelineConfiguration.getPipelineId()));
      startOutput.put("pipelineTitle", Field.create(this.pipelineConfiguration.getTitle()));
      startOutput.put("startedSuccessfully", Field.create(true));
      if (!this.conf.runInBackground) {
         startOutput.put("finishedSuccessfully", Field.create(Constants.PIPELINE_SUCCESS_STATES.contains(pipelineStateJson.getStatus())));
         MetricRegistryJson jobMetrics = StartPipelineCommon.getPipelineMetrics(this.objectMapper, pipelineStateJson);
         startOutput.put("pipelineMetrics", CommonUtil.getMetricsField(jobMetrics));
      }

      startOutput.put("pipelineStatus", Field.create(pipelineStateJson.getStatus().toString()));
      startOutput.put("pipelineStatusMessage", Field.create(pipelineStateJson.getMessage()));
      if (!this.conf.runInBackground) {
         SourceOffsetJson sourceOffset = this.managerApi.getCommittedOffsets(this.pipelineIdConfig.pipelineId, "0");
         startOutput.put("committedOffsetsStr", Field.create(this.objectMapper.writeValueAsString(sourceOffset)));
      }

      this.responseField = Field.createListMap(startOutput);
   }
}
