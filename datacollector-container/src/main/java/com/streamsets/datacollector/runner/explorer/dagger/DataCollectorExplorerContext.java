package com.streamsets.datacollector.runner.explorer.dagger;

import com.streamsets.datacollector.config.StageDefinition;
import com.streamsets.datacollector.runner.Pipe;
import com.streamsets.datacollector.runner.Pipeline;
import com.streamsets.datacollector.runner.StageRuntime;
import com.streamsets.datacollector.runner.explorer.Explorer;
import com.streamsets.datacollector.runner.explorer.tabular.TabularExplorerSearcher;
import com.streamsets.datacollector.validation.IssueCreator;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.systemexplorer.api.ExplorerData;
import com.streamsets.systemexplorer.api.ExplorerDataBoundaries;
import com.streamsets.systemexplorer.api.ExplorerLoader;
import com.streamsets.systemexplorer.api.ExplorerRequestContext;
import com.streamsets.systemexplorer.api.ExplorerSchema;
import com.streamsets.systemexplorer.api.ExplorerSearcher;

import java.util.List;

public class DataCollectorExplorerContext implements Explorer.Context {
   public static class NO_OP_EXPLORER_LOADER_CLASS implements ExplorerLoader<Object, Void> {
      public ExplorerData getEmptyData() {
         return NoOp.NOOP.getEmptyData();
      }

      public void load(ExplorerData explorerData, ExplorerDataBoundaries explorerDataBoundaries) {
      }
   };
   public static final NO_OP_EXPLORER_LOADER_CLASS NO_OP_EXPLORER_LOADER = new NO_OP_EXPLORER_LOADER_CLASS();
   private final Pipeline pipeline;
   private final Pipe pipe;
   private final StageRuntime stageRuntime;
   private final ExplorerSchema schema;
   private ExplorerLoader explorerLoader;
   private ExplorerSearcher explorerSearcher;

   public DataCollectorExplorerContext(Pipeline pipeline, Pipe pipe) {
      this.pipeline = pipeline;
      this.pipe = pipe;
      this.stageRuntime = pipe.getStage();
      StageDefinition stageDef = pipe.getStage().getDefinition();
      this.schema = stageDef.getExplorerSchema();
      this.explorerLoader = NO_OP_EXPLORER_LOADER;
      this.explorerSearcher = new TabularExplorerSearcher(this.schema);
   }

   public String getPipelineId() {
      return this.pipeline.getPipelineConf().getPipelineId();
   }

   public String getStageId() {
      return this.pipe.getStage().getInfo().getInstanceName();
   }

   public ExplorerSchema getSchema() {
      return this.schema;
   }

   public ExplorerLoader getLoader() {
      return this.explorerLoader;
   }

   public ExplorerSearcher getSearcher() {
      return this.explorerSearcher;
   }

   public IssueCreator getIssueCreator() {
      return IssueCreator.getStage(this.getStageId());
   }

   public Stage.Info getStageInfo() {
      return this.stageRuntime.getInfo();
   }

   public Stage.Context getStageContext() {
      return this.stageRuntime.getContext();
   }
}
