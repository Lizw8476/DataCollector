package com.streamsets.datacollector.runner.explorer;

public interface ExplorerService {
   ExplorerPipeline convertToExplorerPipeline(Object var1);

   Explorer getExplorer(String var1, ExplorerPipeline var2, String var3);

   Explorer getExplorer(String var1);

   public interface ExplorerPipeline {
   }
}
