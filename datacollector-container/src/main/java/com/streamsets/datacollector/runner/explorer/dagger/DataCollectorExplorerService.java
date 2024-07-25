package com.streamsets.datacollector.runner.explorer.dagger;

import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.config.ConfigDefinition;
import com.streamsets.datacollector.runner.Pipe;
import com.streamsets.datacollector.runner.PipeRunner;
import com.streamsets.datacollector.runner.Pipeline;
import com.streamsets.datacollector.runner.explorer.AbstractExplorerService;
import com.streamsets.datacollector.runner.explorer.AsyncCommandExecutor;
import com.streamsets.datacollector.runner.explorer.AsyncExplorer;
import com.streamsets.datacollector.runner.explorer.Explorer;
import com.streamsets.datacollector.runner.explorer.ExplorerService;
import com.streamsets.datacollector.runner.explorer.ExplorerUtils;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import com.streamsets.systemexplorer.api.ExplorerSchema;
import java.util.stream.Stream;
import javax.inject.Inject;
import javax.inject.Named;
import org.apache.commons.codec.digest.DigestUtils;

public class DataCollectorExplorerService extends AbstractExplorerService {
   public static final String LOAD_TIMEOUT = "explorer.load.timeout.secs";
   public static final int LOAD_TIMEOUT_DEFAULT = 300;
   public static final String CACHE_MAX_SIZE = "explorer.cache.maxSize";
   public static final int CACHE_MAX_SIZE_DEFAULT = 100;
   public static final String CACHE_TTL = "explorer.cache.ttl.secs";
   public static final int CACHE_TTL_DEFAULT = 600;
   public static final String MAX_THREADS = "explorer.maxThreads";
   public static final int MAX_THREADS_DEFAULT = 10;
   public static final String MAX_CONCURRENT_SEARCHES = "explorer.maxConcurrentSearches";
   public static final int MAX_CONCURRENT_SEARCHES_DEFAULT = 3;
   private final AsyncCommandExecutor asyncCommandExecutor;
   private final int maxConcurrentSearches;

   @Inject
   public DataCollectorExplorerService(@Named("previewExecutor") SafeScheduledExecutorService executorService, Configuration configuration) {
      super(executorService, configuration.get("explorer.cache.maxSize", 100), configuration.get("explorer.cache.ttl.secs", 600));
      this.asyncCommandExecutor = new AsyncCommandExecutor(configuration.get("explorer.maxThreads", 10), "explorer");
      this.maxConcurrentSearches = configuration.get("explorer.maxConcurrentSearches", 3);
   }

   public ExplorerService.ExplorerPipeline convertToExplorerPipeline(Object pipeline) {
      return new DataCollectorExplorerPipeline((Pipeline)pipeline);
   }

   String getExplorerConfigsSignature(Pipeline pipeline, Pipe pipe) {
      return ExplorerUtils.getConfigValuesSignature(ExplorerUtils.getConfigs(ImmutableList.builder().
                      addAll(ExplorerUtils.getExplorerRequiredConfigDefs(pipe.getStage().getDefinition().getConfigDefinitions())).
                      addAll(ExplorerUtils.getExplorerUseForExplorerLoadConfigDefs(pipe.getStage().getDefinition().getConfigDefinitions())).build(),
              (configDef) -> {
         return pipe.getStage().getConfiguration().getConfig(((ConfigDefinition)configDef).getName());
      }));
   }

   Pipe getExplorerAwareStage(Pipeline pipeline, String stageId) {
      return (Pipe)Stream.concat(Stream.of(pipeline.getSourcePipe()), ((PipeRunner)pipeline.getRunners().get(0)).getPipes().stream()).filter((p) -> {
         return p.getStage().getInfo().getInstanceName().equals(stageId);
      }).filter((p) -> {
         return !(p.getStage().getDefinition().getExplorerSchema() instanceof ExplorerSchema.None);
      }).filter((p) -> {
         return !p.getStage().getDefinition().getExplorerDefinitions().isEmpty();
      }).findFirst().orElseThrow(() -> {
         return new IllegalArgumentException(String.format("Stage '%s' does not define an Explorer schema", stageId));
      });
   }

   protected String getExplorerId(String user, ExplorerService.ExplorerPipeline explorerPipeline, String stageId) {
      Pipeline pipeline = ((DataCollectorExplorerPipeline)explorerPipeline).getPipeline();
      Pipe pipe = this.getExplorerAwareStage(pipeline, stageId);
      String id = user + ":" + pipeline.getPipelineConf().getPipelineId() + ":" + pipe.getStage().getInfo().getInstanceName() + ":" + this.getExplorerConfigsSignature(pipeline, pipe);
      return DigestUtils.sha1Hex(id);
   }

   protected Explorer createExplorer(String explorerId, String user, ExplorerService.ExplorerPipeline explorerPipeline, String stageId) {
      Pipeline pipeline = ((DataCollectorExplorerPipeline)explorerPipeline).getPipeline();
      Pipe pipe = this.getExplorerAwareStage(pipeline, stageId);
      return new AsyncExplorer(explorerId, new DataCollectorExplorerContext(pipeline, pipe), this.asyncCommandExecutor, this.maxConcurrentSearches);
   }

   public void shutdown() {
      this.asyncCommandExecutor.shutdown();
      super.shutdown();
   }

   static class DataCollectorExplorerPipeline implements ExplorerService.ExplorerPipeline {
      private final Pipeline pipeline;

      public DataCollectorExplorerPipeline(Pipeline pipeline) {
         this.pipeline = pipeline;
      }

      public Pipeline getPipeline() {
         return this.pipeline;
      }
   }
}
