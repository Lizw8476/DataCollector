package com.streamsets.datacollector.execution.runner.common;

import com.streamsets.datacollector.blobstore.BlobStoreTask;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.lineage.LineagePublisherTask;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.runner.Observer;
import com.streamsets.datacollector.runner.Pipeline;
import com.streamsets.datacollector.runner.PipelineRuntimeException;
import com.streamsets.datacollector.runner.SourceOffsetTracker;
import com.streamsets.datacollector.runner.UserContext;
import com.streamsets.datacollector.runner.production.ProductionSourceOffsetCommitterOffsetTracker;
import com.streamsets.datacollector.runner.production.ProductionSourceOffsetTracker;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.usagestats.StatsCollector;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.ContainerError;
import com.streamsets.datacollector.validation.PipelineConfigurationValidator;
import com.streamsets.pipeline.api.OffsetCommitter;
import com.streamsets.pipeline.api.StageException;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.inject.Named;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ProductionPipelineBuilder {
   private static final Logger LOG = LoggerFactory.getLogger(ProductionPipelineBuilder.class);
   private static final String PRODUCTION_PIPELINE_SUFFIX = ":production";
   private final StageLibraryTask stageLib;
   private final String name;
   private final String rev;
   private final Configuration configuration;
   private final RuntimeInfo runtimeInfo;
   private final BuildInfo buildInfo;
   private final BlobStoreTask blobStoreTask;
   private final LineagePublisherTask lineagePublisherTask;
   private final StatsCollector statsCollector;
   private final ProductionPipelineRunner runner;
   private final Observer observer;

   public ProductionPipelineBuilder(@Named("name") String name, @Named("rev") String rev, Configuration configuration, RuntimeInfo runtimeInfo, BuildInfo buildInfo, StageLibraryTask stageLib, ProductionPipelineRunner runner, Observer observer, BlobStoreTask blobStoreTask, LineagePublisherTask lineagePublisherTask, StatsCollector statsCollector) {
      this.name = name;
      this.rev = rev;
      this.configuration = configuration;
      this.runtimeInfo = runtimeInfo;
      this.buildInfo = buildInfo;
      this.stageLib = stageLib;
      this.runner = runner;
      this.observer = observer;
      this.blobStoreTask = blobStoreTask;
      this.lineagePublisherTask = lineagePublisherTask;
      this.statsCollector = statsCollector;
      PipelineBeanCreator.prepareForConnections(configuration, runtimeInfo);
   }

   public ProductionPipeline build(UserContext userContext, PipelineConfiguration pipelineConf, long startTime) throws PipelineRuntimeException, StageException {
      return this.build(userContext, pipelineConf, startTime, Collections.emptyList(), null, new HashMap());
   }

   public ProductionPipeline build(UserContext userContext, PipelineConfiguration pipelineConf, long startTime, List interceptorConfs, Map runtimeParameters, Map connections) throws PipelineRuntimeException, StageException {
      PipelineConfigurationValidator validator = (new PipelineConfigurationValidator.Builder()).setStageLibraryTask(this.stageLib).setBuildInfo(this.buildInfo).setName(this.name).setPipelineConfiguration(pipelineConf).setUser(userContext.getUser()).setConnections(connections).build();
      pipelineConf = validator.validate();
      if (validator.getIssues().hasIssues()) {
         throw new PipelineRuntimeException(ContainerError.CONTAINER_0158, new Object[]{validator.getIssues().getIssues().size()});
      } else {
         Pipeline pipeline = (new Pipeline.Builder(this.stageLib, this.configuration, this.runtimeInfo, this.name + ":production", this.name, this.rev, userContext, pipelineConf, startTime, this.blobStoreTask, this.lineagePublisherTask, this.statsCollector, interceptorConfs, connections)).setObserver(this.observer).build(this.runner, runtimeParameters);
         Object sourceOffsetTracker;
         if (pipeline.getSource() instanceof OffsetCommitter) {
            sourceOffsetTracker = new ProductionSourceOffsetCommitterOffsetTracker(this.name, this.rev, this.runtimeInfo, (OffsetCommitter)pipeline.getSource());
         } else {
            sourceOffsetTracker = new ProductionSourceOffsetTracker(this.name, this.rev, this.runtimeInfo);
         }

         this.runner.setOffsetTracker((SourceOffsetTracker)sourceOffsetTracker);
         this.runner.setPipelineStartTime(startTime);
         this.runner.setParameters(pipeline.getPipelineConfig().constants);
         return new ProductionPipeline(this.name, this.rev, pipelineConf, this.configuration, pipeline, pipeline.getPipelineConfig().shouldRetry);
      }
   }
}
