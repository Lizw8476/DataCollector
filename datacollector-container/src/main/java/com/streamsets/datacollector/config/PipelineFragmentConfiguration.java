package com.streamsets.datacollector.config;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.store.PipelineInfo;
import com.streamsets.datacollector.validation.Issues;
import com.streamsets.datacollector.validation.PipelineFragmentConfigurationValidator;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.apache.commons.collections.CollectionUtils;

public class PipelineFragmentConfiguration implements Serializable {
   protected final Map uiInfo;
   protected int schemaVersion;
   protected int version;
   protected String pipelineId;
   protected String fragmentInstanceId;
   protected UUID uuid;
   protected String title;
   protected String description;
   protected List<PipelineFragmentConfiguration> fragments;
   protected List<StageConfiguration> stages;
   protected List<StageConfiguration> resolvedStages; // resolved stages from fragments
   protected Issues issues;
   protected List<Config> configuration;
   protected Map<String, Object> metadata;
   private PipelineInfo info;
   protected boolean previewable;
   protected StageConfiguration testOriginStage;
   public static final String FRAGMENT_SOURCE_STAGE_NAME = "com_streamsets_pipeline_stage_origin_fragment_FragmentSource";
   public static final String FRAGMENT_PROCESSOR_STAGE_NAME = "com_streamsets_pipeline_stage_processor_fragment_FragmentProcessor";
   public static final String FRAGMENT_TARGET_STAGE_NAME = "com_streamsets_pipeline_stage_destination_fragment_FragmentTarget";
   public static final String CONF_FRAGMENT_ID = "conf.fragmentId";
   public static final String CONF_FRAGMENT_INSTANCE_ID = "conf.fragmentInstanceId";
   private static final List FRAGMENT_STAGE_NAMES = ImmutableList.of("com_streamsets_pipeline_stage_origin_fragment_FragmentSource", "com_streamsets_pipeline_stage_processor_fragment_FragmentProcessor", "com_streamsets_pipeline_stage_destination_fragment_FragmentTarget");

   public PipelineFragmentConfiguration(UUID uuid, int version, int schemaVersion, String title, String pipelineId, String fragmentInstanceId, String description, List fragments, List stages, Map uiInfo, List configuration, StageConfiguration testOriginStage) {
      this.uuid = (UUID)Preconditions.checkNotNull(uuid, "uuid cannot be null");
      this.version = version;
      this.issues = new Issues();
      this.schemaVersion = schemaVersion;
      this.title = title;
      this.pipelineId = pipelineId;
      this.fragmentInstanceId = fragmentInstanceId;
      this.description = description;
      this.fragments = (List)Optional.ofNullable(fragments).orElse(Collections.emptyList());
      this.stages = stages != null ? stages : Collections.emptyList();
      this.uiInfo = uiInfo != null ? new HashMap(uiInfo) : new HashMap();
      this.configuration = new ArrayList(configuration);
      this.testOriginStage = testOriginStage;
      this.processStages();
   }

   public void setInfo(PipelineInfo info) {
      this.info = info;
   }

   @JsonIgnore
   public void setPipelineInfo(PipelineInfo info) {
      this.info = info;
   }

   public int getSchemaVersion() {
      return this.schemaVersion;
   }

   public void setSchemaVersion(int schemaVersion) {
      this.schemaVersion = schemaVersion;
   }

   public void setVersion(int version) {
      this.version = version;
   }

   public int getVersion() {
      return this.version;
   }

   public String getPipelineId() {
      return this.pipelineId;
   }

   public void setPipelineId(String pipelineId) {
      this.pipelineId = pipelineId;
   }

   public String getFragmentInstanceId() {
      return this.fragmentInstanceId;
   }

   public PipelineFragmentConfiguration setFragmentInstanceId(String fragmentInstanceId) {
      this.fragmentInstanceId = fragmentInstanceId;
      return this;
   }

   public String getTitle() {
      return this.title;
   }

   public void setTitle(String title) {
      this.title = title;
   }

   public void setDescription(String description) {
      this.description = description;
   }

   public String getDescription() {
      return this.description;
   }

   public PipelineInfo getInfo() {
      return this.info;
   }

   public List<PipelineFragmentConfiguration> getFragments() {
      return this.fragments;
   }

   public void setFragments(List fragments) {
      this.fragments = fragments;
   }

   public List<StageConfiguration> getStages() {
      return this.resolvedStages;
   }

   public List<StageConfiguration> getOriginalStages() {
      return this.stages;
   }

   public void setStages(List stages) {
      this.resolvedStages = stages;
   }

   public void setOriginalStages(List stages) {
      this.stages = stages;
   }

   public void setUuid(UUID uuid) {
      this.uuid = uuid;
   }

   public UUID getUuid() {
      return this.uuid;
   }

   public void setIssues(Issues issues) {
   }

   public void setValidation(PipelineFragmentConfigurationValidator validation) {
      this.issues = validation.getIssues();
      this.previewable = validation.canPreview();
   }

   public Issues getIssues() {
      return this.issues;
   }

   public void setValid(boolean dummy) {
   }

   public void setPreviewable(boolean dummy) {
   }

   public boolean isValid() {
      return this.issues != null && !this.issues.hasIssues();
   }

   public boolean isPreviewable() {
      return this.issues != null && this.previewable;
   }

   public Map getUiInfo() {
      return this.uiInfo;
   }

   public void setConfiguration(List configuration) {
      this.configuration = configuration;
   }

   public List<Config> getConfiguration() {
      return this.configuration;
   }

   public Config getConfiguration(String name) {
      Iterator var2 = this.configuration.iterator();

      Config config;
      do {
         if (!var2.hasNext()) {
            return null;
         }

         config = (Config)var2.next();
      } while(!config.getName().equals(name));

      return config;
   }

   public void addConfiguration(Config config) {
      boolean found = false;

      for(int i = 0; !found && i < this.configuration.size(); ++i) {
         if (((Config)this.configuration.get(i)).getName().equals(config.getName())) {
            this.configuration.set(i, config);
            found = true;
         }
      }

      if (!found) {
         this.configuration.add(config);
      }

   }

   public StageConfiguration getTestOriginStage() {
      return this.testOriginStage;
   }

   public void setTestOriginStage(StageConfiguration testOriginStage) {
      this.testOriginStage = testOriginStage;
   }

   public String toString() {
      return Utils.format("PipelineConfiguration[version='{}' uuid='{}' valid='{}' previewable='{}' configuration='{}']", new Object[]{this.getVersion(), this.getUuid(), this.isValid(), this.isPreviewable(), this.getConfiguration()});
   }

   public Map getMetadata() {
      return this.metadata;
   }

   public void setMetadata(Map metadata) {
      this.metadata = metadata;
   }

   private void processStages() {
      if (CollectionUtils.isEmpty(this.fragments)) {
         this.resolvedStages = this.stages;
      } else {
         this.resolvedStages = new ArrayList();
         this.stages.forEach((stageInstance) -> {
            if (isFragmentStage(stageInstance)) {
               this.resolvedStages.addAll(this.getFragmentStages(stageInstance));
            } else {
               this.resolvedStages.add(stageInstance);
            }

         });
      }

   }

   public static boolean isFragmentStage(StageConfiguration stageInstance) {
      return FRAGMENT_STAGE_NAMES.contains(stageInstance.getStageName());
   }

   private List getFragmentStages(StageConfiguration stageInstance) {
      Config fragmentIdConfig = stageInstance.getConfig("conf.fragmentId");
      Config fragmentInstanceIdConfig = stageInstance.getConfig("conf.fragmentInstanceId");
      if (fragmentIdConfig != null && fragmentInstanceIdConfig != null) {
         String fragmentId = (String)fragmentIdConfig.getValue();
         String fragmentInstanceId = (String)fragmentInstanceIdConfig.getValue();
         PipelineFragmentConfiguration fragment = (PipelineFragmentConfiguration)this.getFragments().stream().filter((f) -> {
            return f.getFragmentInstanceId().equals(fragmentInstanceId) && f.getPipelineId().equals(fragmentId);
         }).findFirst().orElse(null);
         if (fragment != null) {
            return fragment.getStages();
         }
      }

      return Collections.emptyList();
   }
}
