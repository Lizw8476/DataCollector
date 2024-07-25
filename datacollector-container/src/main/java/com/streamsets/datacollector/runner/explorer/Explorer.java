package com.streamsets.datacollector.runner.explorer;

import com.streamsets.datacollector.validation.IssueCreator;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.systemexplorer.api.ExplorerLoader;
import com.streamsets.systemexplorer.api.ExplorerSchema;
import com.streamsets.systemexplorer.api.ExplorerSearcher;

public interface Explorer {
   String getId();

   String getPipelineId();

   String getStageId();

   Loader.Response load(boolean var1, long var2);

   Loader.Response getLoad();

   Loader.Response cancelLoad();

   Searcher.Response search(ExplorerSearcher.SearchRequest var1, long var2);

   Searcher.Response getSearch(String var1);

   Searcher.Response cancelSearch(String var1);

   void discard();

   public interface Context {
      String getPipelineId();

      String getStageId();

      ExplorerSchema getSchema();

      ExplorerLoader getLoader();

      ExplorerSearcher getSearcher();

      IssueCreator getIssueCreator();

      Stage.Info getStageInfo();

      Stage.Context getStageContext();
   }
}
