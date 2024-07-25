package com.streamsets.pipeline.stage.origin.snowflake;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.destination.snowflake.StageLocation;
import com.streamsets.pipeline.stage.lib.common.snowflake.JdbcViewDefStore;
import com.streamsets.pipeline.stage.lib.common.snowflake.SnowflakeBaseConfig;
import com.streamsets.pipeline.stage.lib.common.snowflake.SnowflakeBaseDataConfig;
import com.streamsets.pipeline.stage.lib.common.snowflake.utils.SqlUtils;
import com.streamsets.pipeline.stage.origin.snowflake.definitions.SnowflakeSourceConfigs;
import com.streamsets.stage.config.definitions.CacheTableDefStore;
import com.streamsets.stage.config.definitions.TableDefStore;
import com.streamsets.stage.config.utils.DataSourceOperator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SnowflakeBulkSourceConfig extends SnowflakeBaseConfig implements SnowflakeSourceConfigs {
   private static final Logger LOG = LoggerFactory.getLogger(SnowflakeBulkSourceConfig.class);
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      min = 1L,
      label = "Max Batch Size",
      description = "Maximum numbers of records per batch.",
      displayPosition = 1,
      displayMode = DisplayMode.ADVANCED,
      group = "TABLE_DEFINITION"
   )
   public int maxBatchSize;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Read values as String",
      description = "If enabled, the types of the values read will always be a String",
      displayPosition = 1,
      displayMode = DisplayMode.ADVANCED,
      group = "TABLE_DEFINITION"
   )
   public boolean readValuesAsString;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      label = "Maximum Stage File Reader Threads",
      description = "Threads used to download remote staging files generated in the staging. These thread pool is created per connection thread.",
      type = Type.NUMBER,
      defaultValue = "1",
      min = 1L,
      max = 100L,
      displayPosition = 121,
      group = "DESTINATION"
   )
   public int stageFileReaderPoolSize;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      label = "Maximum Stage File Processing Threads",
      description = "Threads used to create records from local files downloaded from the staging. These thread pool is created per connection thread.",
      type = Type.NUMBER,
      defaultValue = "1",
      min = 1L,
      max = 100L,
      displayPosition = 122,
      group = "DESTINATION"
   )
   public int stageFileProcessorPoolSize;
   @ConfigDefBean
   public TableConfigBean tableConfig = new TableConfigBean();
   private TableDefStore viewDefStore;

   public List init(Stage.Context context, SnowflakeBaseDataConfig dataConfigs, StageLocation stageLocation) {
      List issues = super.init(context, dataConfigs, stageLocation, false, false);
      if (issues.isEmpty()) {
         if (context.getRunnerId() == 0) {
            this.viewDefStore = new CacheTableDefStore(JdbcViewDefStore.builder().setDataSourceOperator(this.dataSourceOperator).setDatabase(this.getDatabase()).setSchema(this.getSchema()).setUpperCaseSchema(dataConfigs.isUpperCaseSchema()).build());
            context.getStageRunnerSharedMap().put("snowflake.viewDefStore", this.viewDefStore);
         } else {
            this.viewDefStore = (TableDefStore)context.getStageRunnerSharedMap().get("snowflake.viewDefStore");
         }
      }

      return issues;
   }

   public TableDefStore getViewDefStore() {
      return this.viewDefStore;
   }

   DataSourceOperator getDataSourceOperator() {
      return this.snowflakeConfigContext.getDataSourceOperator();
   }

   String getShowTablesDdl(String tableNameInclusionPattern) {
      return SqlUtils.getShowTablesDdl(this.getDatabase(), this.getSchema(), tableNameInclusionPattern, this.getDataConfigs().isUpperCaseSchema());
   }

   String getShowViewsDdl(String viewNameInclusionPattern) {
      return SqlUtils.getShowViewsDdl(this.getDatabase(), this.getSchema(), viewNameInclusionPattern, this.getDataConfigs().isUpperCaseSchema());
   }
}
