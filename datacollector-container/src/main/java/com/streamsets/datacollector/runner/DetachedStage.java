package com.streamsets.datacollector.runner;

import com.codahale.metrics.MetricRegistry;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamsets.datacollector.antennadoctor.AntennaDoctor;
import com.streamsets.datacollector.antennadoctor.engine.context.AntennaDoctorStageContext;
import com.streamsets.datacollector.config.DetachedStageConfiguration;
import com.streamsets.datacollector.creation.CreationError;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.creation.StageBean;
import com.streamsets.datacollector.email.EmailSender;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.lineage.LineagePublisherDelegator;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.restapi.bean.DetachedStageConfigurationJson;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.usagestats.StatsCollector;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.validation.DetachedStageValidator;
import com.streamsets.datacollector.validation.IssueCreator;
import com.streamsets.pipeline.api.DeliveryGuarantee;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.systemexplorer.api.ExplorerSchema.None;
import java.io.IOException;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class DetachedStage {
   private static final Logger LOG = LoggerFactory.getLogger(DetachedStage.class);
   private static final DetachedStage INSTANCE = new DetachedStage() {
   };

   public static DetachedStage get() {
      return INSTANCE;
   }

   public DetachedStageRuntime createDetachedStage(String jsonDefinition, StageLibraryTask stageLibrary, String pipelineId, String pipelineTitle, String rev, Stage.UserContext userContext, MetricRegistry metrics, ExecutionMode executionMode, DeliveryGuarantee deliveryGuarantee, BuildInfo buildInfo, RuntimeInfo runtimeInfo, EmailSender emailSender, Configuration configuration, long startTime, LineagePublisherDelegator lineagePublisherDelegator, Class klass, List errors) {
      DetachedStageConfiguration stageConf;
      try {
         ObjectMapper objectMapper = ObjectMapperFactory.get();
         DetachedStageConfigurationJson stageConfJson = (DetachedStageConfigurationJson)objectMapper.readValue(jsonDefinition, DetachedStageConfigurationJson.class);
         stageConf = stageConfJson.getDetachedStageConfiguration();
      } catch (IOException var22) {
         LOG.error(CreationError.CREATION_0900.getMessage(), var22.toString(), var22);
         errors.add(IssueCreator.getPipeline().create(CreationError.CREATION_0900, var22.toString()));
         return null;
      }

      return this.createDetachedStage(stageConf, stageLibrary, pipelineId, pipelineTitle, rev, userContext, metrics, executionMode, deliveryGuarantee, buildInfo, runtimeInfo, emailSender, configuration, startTime, lineagePublisherDelegator, klass, errors);
   }

   public DetachedStageRuntime createDetachedStage(DetachedStageConfiguration stageConf, StageLibraryTask stageLibrary, String pipelineId, String pipelineTitle, String rev, Stage.UserContext userContext, MetricRegistry metrics, ExecutionMode executionMode, DeliveryGuarantee deliveryGuarantee, BuildInfo buildInfo, RuntimeInfo runtimeInfo, EmailSender emailSender, Configuration configuration, long startTime, LineagePublisherDelegator lineagePublisherDelegator, Class klass, List errors) {
      DetachedStageValidator validator = new DetachedStageValidator(stageLibrary, stageConf);
      DetachedStageConfiguration detachedStageConfiguration = validator.validate();
      if (detachedStageConfiguration.getIssues().hasIssues()) {
         errors.addAll(detachedStageConfiguration.getIssues().getIssues());
         return null;
      } else {
         final StageBean stageBean = PipelineBeanCreator.get().createStageBean(true, stageLibrary, stageConf.getStageConfiguration(), false, false, false, Collections.emptyMap(), null, userContext.getUser(), new HashMap(), errors);
         if (!errors.isEmpty()) {
            return null;
         } else {
            Stage.Info stageInfo = new Stage.Info() {
               public String getName() {
                  return stageBean.getDefinition().getName();
               }

               public int getVersion() {
                  return stageBean.getDefinition().getVersion();
               }

               public String getInstanceName() {
                  return stageBean.getConfiguration().getInstanceName();
               }

               public String getLabel() {
                  return stageBean.getConfiguration().getInstanceName();
               }
            };
            StageContext context = new StageContext(pipelineId, pipelineTitle, null, rev, null, Collections.emptyList(), userContext, stageBean.getDefinition().getType(), 0, false, metrics, stageBean.getDefinition().getConfigDefinitions(), stageBean.getSystemConfigs().stageOnRecordError, Collections.emptyList(), Collections.emptyMap(), stageInfo, executionMode, deliveryGuarantee, buildInfo, runtimeInfo, emailSender, configuration, Collections.emptyMap(), startTime, lineagePublisherDelegator, Collections.emptyMap(), false, null, null, null, false, None.NONE);
            return DetachedStageRuntime.create(stageBean, stageInfo, context, klass);
         }
      }
   }
}
