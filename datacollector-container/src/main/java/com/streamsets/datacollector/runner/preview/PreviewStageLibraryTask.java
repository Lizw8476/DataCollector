package com.streamsets.datacollector.runner.preview;

import com.streamsets.datacollector.config.ConfigGroupDefinition;
import com.streamsets.datacollector.config.ConnectionDefinition;
import com.streamsets.datacollector.config.LineagePublisherDefinition;
import com.streamsets.datacollector.config.PipelineDefinition;
import com.streamsets.datacollector.config.PipelineFragmentDefinition;
import com.streamsets.datacollector.config.PipelineRulesDefinition;
import com.streamsets.datacollector.config.RawSourceDefinition;
import com.streamsets.datacollector.config.ServiceDefinition;
import com.streamsets.datacollector.config.StageDefinition;
import com.streamsets.datacollector.config.StageLibraryDefinition;
import com.streamsets.datacollector.config.StageLibraryDelegateDefinitition;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.task.TaskWrapper;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.StageType;
import com.streamsets.pipeline.api.StageUpgrader;
import com.streamsets.systemexplorer.api.ExplorerSchema.None;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

public class PreviewStageLibraryTask extends TaskWrapper implements StageLibraryTask {
   public static final String LIBRARY = ":system:";
   public static final String NAME = ":plug:";
   public static final int VERSION = 1;
   private static final StageLibraryDefinition PREVIEW_LIB = new StageLibraryDefinition(PreviewStageLibraryTask.class.getClassLoader(), ":system:", "Preview", new Properties(), (Class[])null, null, null);
   private static final StageDefinition PLUG_STAGE;
   private final StageLibraryTask library;

   public PreviewStageLibraryTask(StageLibraryTask library) {
      super(library);
      this.library = library;
   }

   public PipelineDefinition getPipeline() {
      return this.library.getPipeline();
   }

   public PipelineFragmentDefinition getPipelineFragment() {
      return this.library.getPipelineFragment();
   }

   public PipelineRulesDefinition getPipelineRules() {
      return this.library.getPipelineRules();
   }

   public List getStages() {
      return this.library.getStages();
   }

   public List getLineagePublisherDefinitions() {
      return this.library.getLineagePublisherDefinitions();
   }

   public LineagePublisherDefinition getLineagePublisherDefinition(String library, String name) {
      return this.library.getLineagePublisherDefinition(library, name);
   }

   public List getCredentialStoreDefinitions() {
      return this.library.getCredentialStoreDefinitions();
   }

   public List getServiceDefinitions() {
      return this.library.getServiceDefinitions();
   }

   public ServiceDefinition getServiceDefinition(Class serviceInterface, boolean forExecution) {
      return this.library.getServiceDefinition(serviceInterface, forExecution);
   }

   public List getInterceptorDefinitions() {
      return this.library.getInterceptorDefinitions();
   }

   public StageDefinition getStage(String library, String name, boolean forExecution) {
      StageDefinition def;
      if (":system:".equals(library) && ":plug:".equals(name)) {
         def = PLUG_STAGE;
      } else {
         def = this.library.getStage(library, name, forExecution);
      }

      return def;
   }

   public Map getLibraryNameAliases() {
      return this.library.getLibraryNameAliases();
   }

   public Map getStageNameAliases() {
      return this.library.getStageNameAliases();
   }

   public List getStageLibraryDelegateDefinitions() {
      return this.library.getStageLibraryDelegateDefinitions();
   }

   public StageLibraryDelegateDefinitition getStageLibraryDelegateDefinition(String stageLibrary, Class exportedInterface) {
      return this.library.getStageLibraryDelegateDefinition(stageLibrary, exportedInterface);
   }

   public List<StageLibraryDefinition> getLoadedStageLibraries() {
      return this.library.getLoadedStageLibraries();
   }

   public void releaseStageClassLoader(ClassLoader classLoader) {
      if (classLoader != PLUG_STAGE.getClass().getClassLoader()) {
         this.library.releaseStageClassLoader(classLoader);
      }

   }

   public List getRepositoryManifestList() {
      return null;
   }

   public boolean isMultipleOriginSupported() {
      return false;
   }

   public List getLegacyStageLibs() {
      return this.library.getLegacyStageLibs();
   }

   public Map getEventDefinitions() {
      return this.library.getEventDefinitions();
   }

   public StageLibraryDefinition getStageLibraryDefinition(String libraryName) {
      return this.library.getStageLibraryDefinition(libraryName);
   }

   public Collection<ConnectionDefinition> getConnections() {
      return this.library.getConnections();
   }

   public ConnectionDefinition getConnection(String type) {
      return this.library.getConnection(type);
   }

   public Set getConnectionVerifiers(String type) {
      return this.library.getConnectionVerifiers(type);
   }

   public List getStageDefinitionMinimalList() {
      return null;
   }

   static {
      PLUG_STAGE = new StageDefinition(null, PREVIEW_LIB, false, PreviewPlugTarget.class, ":plug:", 1, "previewPlug", "Preview Plug", StageType.TARGET, false, false, false, false, Collections.emptyList(), Collections.emptyList(), null, "", null, false, 0, null, Arrays.asList(ExecutionMode.STANDALONE), false, new StageUpgrader.Default(), Collections.emptyList(), false, "", false, false, false, false, Collections.emptyList(), Collections.emptyList(), false, false, -1, null, false, Collections.emptyList(), null, Collections.emptyList(), None.NONE, false, Collections.emptyList(), "");
   }
}
