package com.streamsets.pipeline.stage.lib.common.snowflake.definitions;

import com.streamsets.pipeline.stage.destination.snowflake.StageLocation;
import com.streamsets.stage.config.definitions.DataLoadingConfigs;

public interface SnowflakeConfigs extends DataLoadingConfigs {
   String getStage();

   String getStageDatabase();

   String getStageSchema();

   StageLocation getStageLocation();

   String getFileFormatName();

   String getOnErrorStage();
}
