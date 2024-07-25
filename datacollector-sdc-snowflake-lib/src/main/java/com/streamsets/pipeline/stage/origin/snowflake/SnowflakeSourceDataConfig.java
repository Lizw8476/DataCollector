package com.streamsets.pipeline.stage.origin.snowflake;

import com.streamsets.pipeline.stage.lib.common.snowflake.SnowflakeBaseDataConfig;
import com.streamsets.stage.config.definitions.SourceDataConfigs;

public class SnowflakeSourceDataConfig extends SnowflakeBaseDataConfig implements SourceDataConfigs {
   public boolean isUpperCaseSchema() {
      return false;
   }
}
