package com.streamsets.datacollector.runner.preview;

import com.streamsets.datacollector.blobstore.BlobStoreTask;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.StageConfiguration;
import com.streamsets.datacollector.config.StageDefinition;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.lineage.LineagePublisherTask;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.runner.Pipeline;
import com.streamsets.datacollector.runner.PipelineRunner;
import com.streamsets.datacollector.runner.PipelineRuntimeException;
import com.streamsets.datacollector.runner.UserContext;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.usagestats.StatsCollector;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.util.ValidationUtil;
import com.streamsets.datacollector.validation.Issues;
import com.streamsets.datacollector.validation.PipelineConfigurationValidator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class PreviewPipelineBuilder {
   private final StageLibraryTask stageLib;
   private final BuildInfo buildInfo;
   private final Configuration configuration;
   private final RuntimeInfo runtimeInfo;
   private final String name;
   private final String rev;
   private PipelineConfiguration pipelineConf;
   private final String endStageInstanceName;
   private final BlobStoreTask blobStoreTask;
   private final LineagePublisherTask lineagePublisherTask;
   private final StatsCollector statsCollector;
   private final boolean testOrigin;
   private final List interceptorConfs;
   private Map connections;

   private StageConfiguration createPlugStage(List lanes) {
      StageConfiguration stageConf = new StageConfiguration(":plug:" + UUID.randomUUID().toString(), ":system:", ":plug:", 1, Collections.emptyList(), Collections.emptyMap(), Collections.emptyList(), lanes, Collections.emptyList(), Collections.emptyList());
      stageConf.setSystemGenerated();
      return stageConf;
   }

   public PreviewPipelineBuilder(StageLibraryTask stageLib, BuildInfo buildInfo, Configuration configuration, RuntimeInfo runtimeInfo, String name, String rev, PipelineConfiguration pipelineConf, String endStageInstanceName, BlobStoreTask blobStoreTask, LineagePublisherTask lineagePublisherTask, StatsCollector statsCollector, boolean testOrigin, List interceptorConfs, Map connections) {
      this.stageLib = new PreviewStageLibraryTask(stageLib);
      this.buildInfo = buildInfo;
      this.configuration = configuration;
      this.runtimeInfo = runtimeInfo;
      this.name = name;
      this.rev = rev;
      this.pipelineConf = pipelineConf;
      this.endStageInstanceName = endStageInstanceName;
      this.blobStoreTask = blobStoreTask;
      this.lineagePublisherTask = lineagePublisherTask;
      this.statsCollector = statsCollector;
      this.testOrigin = testOrigin;
      this.interceptorConfs = interceptorConfs;
      this.connections = connections;
      PipelineBeanCreator.prepareForConnections(configuration, runtimeInfo);
   }

   public PreviewPipeline build(UserContext userContext, PipelineRunner runner) throws PipelineRuntimeException {
      if (this.testOrigin) {
         StageConfiguration testOrigin = this.pipelineConf.getTestOriginStage();
         StageDefinition testOriginDef = this.stageLib.getStage(testOrigin.getLibrary(), testOrigin.getStageName(), false);
         if (!((StageConfiguration)this.pipelineConf.getStages().get(0)).getEventLanes().isEmpty() && !testOriginDef.isProducingEvents()) {
            throw new PipelineRuntimeException(ContainerError.CONTAINER_0167, new Object[]{testOriginDef.getLabel()});
         }

         StageConfiguration origin = (StageConfiguration)this.pipelineConf.getStages().remove(0);
         testOrigin.setOutputLanes(origin.getOutputLanes());
         testOrigin.setEventLanes(origin.getEventLanes());
         this.pipelineConf.getStages().add(0, this.pipelineConf.getTestOriginStage());
      }

      if (this.endStageInstanceName != null && this.endStageInstanceName.trim().length() > 0) {
         List stages = new ArrayList();
         Set allowedOutputLanes = new HashSet();
         Iterator var16 = this.pipelineConf.getStages().iterator();

         StageConfiguration stageConfiguration;
         while(var16.hasNext()) {
            stageConfiguration = (StageConfiguration)var16.next();
            if (stageConfiguration.getInstanceName().equals(this.endStageInstanceName)) {
               allowedOutputLanes.addAll(stageConfiguration.getInputLanes());
               break;
            }

            stages.add(stageConfiguration);
         }

         ListIterator li = stages.listIterator(stages.size());

         while(li.hasPrevious()) {
            stageConfiguration = (StageConfiguration)li.previous();
            boolean contains = false;
            List outputLanes = stageConfiguration.getOutputLanes();
            Iterator var9 = outputLanes.iterator();

            while(var9.hasNext()) {
               String outputLane = (String)var9.next();
               if (allowedOutputLanes.contains(outputLane)) {
                  contains = true;
                  break;
               }
            }

            if (contains) {
               allowedOutputLanes.addAll(stageConfiguration.getInputLanes());
            } else {
               li.remove();
            }
         }

         this.pipelineConf.setStages(stages);
      }

      PipelineConfigurationValidator validator = (new PipelineConfigurationValidator.Builder()).setStageLibraryTask(this.stageLib).setBuildInfo(this.buildInfo).setName(this.name).setPipelineConfiguration(this.pipelineConf).setUser(userContext.getUser()).setConnections(this.connections).build();
      this.pipelineConf = validator.validate();
      if (validator.getIssues().hasIssues() && !validator.canPreview()) {
         throw new PipelineRuntimeException(ContainerError.CONTAINER_0154, new Object[]{ValidationUtil.getFirstIssueAsString(this.name, validator.getIssues())});
      } else {
         List openLanes = validator.getOpenLanes();
         if (!openLanes.isEmpty()) {
            this.pipelineConf.getStages().add(this.createPlugStage(openLanes));
         }

         Pipeline.Builder builder = new Pipeline.Builder(this.stageLib, this.configuration, this.runtimeInfo, this.name + ":preview", this.name, this.rev, userContext, this.pipelineConf, System.currentTimeMillis(), this.blobStoreTask, this.lineagePublisherTask, this.statsCollector, this.interceptorConfs, this.connections);
         Pipeline pipeline = builder.build(runner);
         if (pipeline != null) {
            return new PreviewPipeline(this.name, this.rev, pipeline, validator.getIssues());
         } else {
            Issues issues = new Issues(builder.getIssues());
            throw new PipelineRuntimeException(issues);
         }
      }
   }

   public Map getConnections() {
      return this.connections;
   }

   public void setConnections(HashMap connections) {
      this.connections = connections;
   }
}
