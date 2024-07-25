package com.streamsets.pipeline.stage.destination.snowflake.definitions;

import com.streamsets.pipeline.stage.destination.snowflake.StageLocation;
import com.streamsets.pipeline.stage.lib.common.snowflake.definitions.SnowflakeConfigs;
import com.streamsets.stage.config.definitions.DataLoadingDestinationConfigs;

public interface SnowflakeTargetConfigs extends SnowflakeConfigs, DataLoadingDestinationConfigs {
   String getStage();

   String getStageDatabase();

   String getStageSchema();

   StageLocation getStageLocation();

   String getFileFormatName();

   boolean isUsePipe();

   String getPipe();

   boolean isPipeAutoCreate();
}
