package com.streamsets.pipeline.stage.origin.snowflake.definitions;

import com.streamsets.pipeline.stage.lib.common.snowflake.definitions.SnowflakeConfigs;
import com.streamsets.stage.config.definitions.DataLoadingSourceConfigs;

public interface SnowflakeSourceConfigs extends SnowflakeConfigs, DataLoadingSourceConfigs {
   default String getTableName() {
      return null;
   }
}
