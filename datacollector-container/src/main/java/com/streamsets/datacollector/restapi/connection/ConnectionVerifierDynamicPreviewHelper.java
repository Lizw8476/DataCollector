package com.streamsets.datacollector.restapi.connection;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.config.ConnectionConfiguration;
import com.streamsets.datacollector.config.StageDefinition;
import com.streamsets.datacollector.config.json.PipelineConfigAndRulesJson;
import com.streamsets.datacollector.dynamicpreview.DynamicPreviewRequestJson;
import com.streamsets.datacollector.event.dto.EventType;
import com.streamsets.datacollector.event.json.DynamicPreviewEventJson;
import com.streamsets.datacollector.event.json.PipelinePreviewEventJson;
import com.streamsets.datacollector.event.json.PipelineSaveEventJson;
import com.streamsets.datacollector.event.json.PipelineStopAndDeleteEventJson;
import com.streamsets.datacollector.execution.preview.common.PreviewError;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.restapi.bean.BeanHelper;
import com.streamsets.datacollector.restapi.bean.ConfigConfigurationJson;
import com.streamsets.datacollector.restapi.bean.ConnectionDefinitionPreviewJson;
import com.streamsets.datacollector.restapi.bean.PipelineConfigurationJson;
import com.streamsets.datacollector.restapi.bean.PipelineEnvelopeJson;
import com.streamsets.datacollector.restapi.bean.StageConfigurationJson;
import com.streamsets.datacollector.restapi.bean.UserJson;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.pipeline.api.StageException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.commons.io.Charsets;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ConnectionVerifierDynamicPreviewHelper {
   private static final Logger LOG = LoggerFactory.getLogger(ConnectionVerifierDynamicPreviewHelper.class);
   private StageLibraryTask stageLibraryTask;

   public ConnectionVerifierDynamicPreviewHelper(StageLibraryTask stageLibraryTask) {
      this.stageLibraryTask = stageLibraryTask;
   }

   public PipelineEnvelopeJson getVerifierDynamicPreviewPipeline(ConnectionDefinitionPreviewJson connection) throws IOException {
      String pipelineTemplateRawJson = this.getTemplatePipelineDefinitionJson();
      PipelineEnvelopeJson pipelineTemplate = (PipelineEnvelopeJson)ObjectMapperFactory.get().readValue(pipelineTemplateRawJson, PipelineEnvelopeJson.class);
      PipelineConfigurationJson pipelineTemplateConfig = pipelineTemplate.getPipelineConfig();
      StageDefinition verifierStageDef = this.stageLibraryTask.getStage(connection.getVerifierDefinition().getLibrary(), connection.getVerifierStageName(), false);
      if (verifierStageDef == null) {
         throw new StageException(PreviewError.PREVIEW_0106, new Object[]{connection.getVerifierStageName(), connection.getVerifierDefinition().getLibrary()});
      } else {
         List verifierConfig = new ArrayList();
         verifierConfig.add(new ConfigConfigurationJson(connection.getVerifierDefinition().getVerifierConnectionSelectionFieldName(), connection.getConnectionId()));
         StageConfigurationJson rawDataStage = (StageConfigurationJson)pipelineTemplateConfig.getStages().get(0);
         rawDataStage.getUiInfo().put("label", "Connection Verifier");
         StageConfigurationJson verifierStage = new StageConfigurationJson(connection.getVerifierStageName().concat("_01"), connection.getVerifierDefinition().getLibrary(), connection.getVerifierStageName(), String.valueOf(verifierStageDef.getVersion()), verifierConfig, rawDataStage.getUiInfo(), ImmutableList.of(), rawDataStage.getOutputLanes(), ImmutableList.of(), ImmutableList.of());
         List verifierStages = Arrays.asList(verifierStage, (StageConfigurationJson)pipelineTemplateConfig.getStages().get(1));
         String pipelineId = UUID.randomUUID().toString() + "-Dynamic-Preview";
         PipelineConfigurationJson verifierConfiguration = new PipelineConfigurationJson(1, Integer.valueOf(connection.getVersion()), pipelineId, "Dynamic Preview Pipeline", "Temporary Pipeline for the Connection Verifier Dynamic Preview", UUID.randomUUID(), pipelineTemplateConfig.getConfiguration(), pipelineTemplateConfig.getUiInfo(), pipelineTemplateConfig.getFragments(), verifierStages, pipelineTemplateConfig.getErrorStage(), pipelineTemplateConfig.getInfo(), pipelineTemplateConfig.getMetadata(), pipelineTemplateConfig.getStatsAggregatorStage(), pipelineTemplateConfig.getStartEventStages(), pipelineTemplateConfig.getStopEventStages(), pipelineTemplateConfig.getTestOriginStage());
         PipelineEnvelopeJson verifierPipeline = new PipelineEnvelopeJson();
         verifierPipeline.setPipelineConfig(verifierConfiguration);
         verifierPipeline.setPipelineRules(pipelineTemplate.getPipelineRules());
         return verifierPipeline;
      }
   }

   public DynamicPreviewEventJson getVerifierDynamicPreviewEvent(PipelineEnvelopeJson verifierPipeline, DynamicPreviewRequestJson dynamicPreviewRequest, UserJson currentUser) {
      PipelinePreviewEventJson pipelinePreviewEvent = this.getPipelinePreviewEvent(verifierPipeline.getPipelineConfig().getPipelineId(), dynamicPreviewRequest, currentUser);
      PipelineSaveEventJson pipelineSaveEvent = this.getPipelineSaveEvent(verifierPipeline, currentUser);
      PipelineStopAndDeleteEventJson pipelineDeleteEvent = getPipelineDeleteEvent(pipelineSaveEvent);
      DynamicPreviewEventJson.Builder previewBuilder = new DynamicPreviewEventJson.Builder();
      previewBuilder.setPreviewEvent(pipelinePreviewEvent, EventType.PREVIEW_CONNECTION.getValue());
      previewBuilder.addBeforeAction(pipelineSaveEvent, EventType.SAVE_PIPELINE.getValue());
      previewBuilder.addAfterAction(pipelineDeleteEvent, EventType.STOP_DELETE_PIPELINE.getValue());
      return previewBuilder.build();
   }

   private PipelinePreviewEventJson getPipelinePreviewEvent(String pipelineId, DynamicPreviewRequestJson dynamicPreviewRequest, UserJson currentUser) {
      PipelinePreviewEventJson previewEvent = new PipelinePreviewEventJson();
      previewEvent.setName(pipelineId);
      previewEvent.setUser(currentUser.getName());
      previewEvent.setRev("0");
      previewEvent.setBatches(dynamicPreviewRequest.getBatches());
      previewEvent.setBatchSize(dynamicPreviewRequest.getBatchSize());
      previewEvent.setTestOrigin(dynamicPreviewRequest.isTestOrigin());
      previewEvent.setTimeoutMillis(dynamicPreviewRequest.getTimeout());
      previewEvent.setSkipTargets(dynamicPreviewRequest.isSkipTargets());
      previewEvent.setSkipLifecycleEvents(dynamicPreviewRequest.isSkipLifecycleEvents());
      previewEvent.setGroups(currentUser.getGroups());
      return previewEvent;
   }

   private PipelineSaveEventJson getPipelineSaveEvent(PipelineEnvelopeJson pipelineEnvelopeJson, UserJson currentUser) {
      PipelineSaveEventJson pipelineSaveEventJson = new PipelineSaveEventJson();
      PipelineConfigAndRulesJson configAndRules = new PipelineConfigAndRulesJson();

      try {
         ObjectMapper objMapper = ObjectMapperFactory.get();
         configAndRules.setPipelineConfig(objMapper.writeValueAsString(pipelineEnvelopeJson.getPipelineConfig()));
         configAndRules.setPipelineRules(objMapper.writeValueAsString(pipelineEnvelopeJson.getPipelineRules()));
      } catch (JsonProcessingException var6) {
         throw new RuntimeException("JsonProcessingException attempting to write pipeline config or rules as String", var6);
      }

      pipelineSaveEventJson.setPipelineConfigurationAndRules(configAndRules);
      pipelineSaveEventJson.setName(pipelineEnvelopeJson.getPipelineConfig().getPipelineId());
      pipelineSaveEventJson.setDescription("Dynamic Preview Pipeline for Connection Verifier");
      pipelineSaveEventJson.setUser(currentUser.getName());
      pipelineSaveEventJson.setRev("0");
      return pipelineSaveEventJson;
   }

   private static PipelineStopAndDeleteEventJson getPipelineDeleteEvent(PipelineSaveEventJson saveEvent) {
      PipelineStopAndDeleteEventJson deleteEvent = new PipelineStopAndDeleteEventJson();
      deleteEvent.setName(saveEvent.getName());
      deleteEvent.setUser(saveEvent.getUser());
      deleteEvent.setRev(saveEvent.getRev());
      return deleteEvent;
   }

   public Map getVerifierConfigurationJson(ConnectionDefinitionPreviewJson connection) {
      List configs = BeanHelper.unwrapConfigConfiguration(connection.getConfiguration());
      Map connectionConfig = new HashMap();
      connectionConfig.put(connection.getConnectionId(), new ConnectionConfiguration(connection.getType(), Integer.valueOf(connection.getVersion()), configs));
      return connectionConfig;
   }

   public ConnectionDefinitionPreviewJson getConnectionPreviewJson(DynamicPreviewRequestJson dynamicPreviewRequest) {
      ConnectionDefinitionPreviewJson connection = null;

      try {
         connection = (ConnectionDefinitionPreviewJson)ObjectMapperFactory.get().readValue(ObjectMapperFactory.get().writeValueAsString(dynamicPreviewRequest.getParameters().get("connection")), ConnectionDefinitionPreviewJson.class);
         connection.setConnectionId(UUID.randomUUID().toString());
      } catch (Exception var4) {
         LOG.error("Exception mapping connection definition", var4);
      }

      return connection;
   }

   private String getTemplatePipelineDefinitionJson() throws IOException {
      return IOUtils.toString(this.getClass().getResource("/com/streamsets/datacollector/restapi/connection/rawDynamicPreviewTemplate.json"), Charsets.UTF_8);
   }
}
