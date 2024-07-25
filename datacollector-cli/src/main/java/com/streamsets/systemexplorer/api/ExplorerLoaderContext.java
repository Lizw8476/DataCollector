package com.streamsets.systemexplorer.api;

public interface ExplorerLoaderContext {
   ExplorerData getData();

   boolean isDataUnbounded();

   void load(ExplorerRequestContext var1, ExplorerDataBoundaries var2);
}
