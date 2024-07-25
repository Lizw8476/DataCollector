package com.streamsets.pipeline.stage.teradata.destination.definitions;

import com.streamsets.stage.config.definitions.DataLoadingDestinationConfigs;

public interface TeradataTargetConfigs extends DataLoadingDestinationConfigs {
   default String getSchema() {
      return "";
   }

   default String getRegionId() {
      return "";
   }
}
