package com.streamsets.systemexplorer.api;

import com.streamsets.pipeline.api.ConfigIssueContext;

public interface ExplorerRequestContext extends ConfigIssueContext {
   ExplorerSchema getExplorerSchema();

   Object getConfigs();
}
