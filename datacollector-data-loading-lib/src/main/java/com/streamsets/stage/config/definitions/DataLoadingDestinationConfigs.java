package com.streamsets.stage.config.definitions;

public interface DataLoadingDestinationConfigs extends DataLoadingConfigs {
   boolean isTableAutoCreate();

   boolean isTableElVar();
}
