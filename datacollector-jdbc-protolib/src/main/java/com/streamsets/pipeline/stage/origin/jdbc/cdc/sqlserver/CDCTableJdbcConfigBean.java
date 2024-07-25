package com.streamsets.pipeline.stage.origin.jdbc.cdc.sqlserver;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.jdbc.JdbcInitErrors;
import com.streamsets.pipeline.lib.jdbc.UnknownTypeAction;
import com.streamsets.pipeline.lib.jdbc.UnknownTypeActionChooserValues;
import com.streamsets.pipeline.lib.jdbc.multithread.BatchTableStrategy;
import com.streamsets.pipeline.lib.jdbc.multithread.BatchTableStrategyChooserValues;
import com.streamsets.pipeline.lib.jdbc.multithread.TableOrderStrategy;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.TableOrderStrategyChooserValues;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CDCTableJdbcConfigBean {
   private static final Logger LOG = LoggerFactory.getLogger(CDCTableJdbcConfigBean.class);
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Table Configs",
      displayPosition = 20,
      group = "TABLE"
   )
   @ListBeanModel
   public List tableConfigs;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1",
      label = "Number of Threads",
      description = "Number of parallel threads that read data",
      displayPosition = 80,
      group = "JDBC",
      min = 1L
   )
   public int numberOfThreads;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Record Format",
      description = "Use bare data records with or without the 'Before Update' record or enriched records that combine both update records into 1 and set the values in 'OldData' and 'Data' fields.",
      displayPosition = 81,
      group = "JDBC",
      defaultValue = "BASIC"
   )
   @ValueChooserModel(RecordFormatChooserValues.class)
   public RecordFormat recordFormat;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use Direct Table Query",
      displayPosition = 82,
      group = "JDBC",
      defaultValue = "false"
   )
   public boolean useTable = false;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "SWITCH_TABLES",
      label = "Per Batch Strategy",
      description = "Determines the strategy for each batch to generate records from.",
      displayPosition = 90,
      group = "JDBC"
   )
   @ValueChooserModel(BatchTableStrategyChooserValues.class)
   public BatchTableStrategy batchTableStrategy;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "-1",
      label = "Batches from Result Set",
      description = "Determines the number of batches that can be generated from the fetched result set after which result set is closed. Leave -1 to keep the result set open as long as possible",
      min = -1L,
      max = 2147483647L,
      displayPosition = 142,
      group = "JDBC",
      dependsOn = "batchTableStrategy",
      triggeredByValue = {"SWITCH_TABLES"}
   )
   public int numberOfBatchesFromRs;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      min = -1L,
      defaultValue = "-1",
      label = "Result Set Cache Size",
      description = "Determines how many open statements/result sets can be cached. Leave -1 to Opt Out and have one statement open per table.",
      displayPosition = 143,
      group = "JDBC",
      dependsOn = "batchTableStrategy",
      triggeredByValue = {"SWITCH_TABLES"}
   )
   public int resultCacheSize;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "NONE",
      label = "Initial Table Order Strategy",
      description = "Determines the strategy for initial table ordering",
      displayPosition = 210,
      group = "ADVANCED"
   )
   @ValueChooserModel(TableOrderStrategyChooserValues.class)
   public TableOrderStrategy tableOrderStrategy;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      min = 0L,
      defaultValue = "1000",
      label = "Fetch Size",
      description = "Fetching all the rows for one query might require several hits to the database. This value controls how many hits will be necessary. To improve performance, set it as large as possible; this will imply larger memory usage. If the value specified is zero, then this hint is ignored.",
      displayPosition = 220,
      group = "JDBC"
   )
   public int fetchSize;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Reconnect for each Query",
      description = "Reconnect to DB Server on each query",
      displayPosition = 230,
      group = "ADVANCED"
   )
   public boolean isReconnect;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "On Unknown Type",
      description = "Action that should be performed when an unknown type is detected in the result set.",
      defaultValue = "STOP_PIPELINE",
      displayPosition = 240,
      group = "ADVANCED"
   )
   @ValueChooserModel(UnknownTypeActionChooserValues.class)
   public UnknownTypeAction unknownTypeAction;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Automatically Reset Offset After Cleanup",
      description = "Activate it to reset the offset after the CDC Cleanup process has been executed to avoid the pipeline to throw an error.",
      defaultValue = "false",
      displayPosition = 900,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED"
   )
   public boolean automaticallyResetOffsetAfterCleanup;
   public static final String TABLE_JDBC_CONFIG_BEAN_PREFIX = "cdcTableJdbcConfigBean.";
   public static final String TABLE_CONFIG = "cdcTableJdbcConfigBean.tableConfigs";
   public static final String NUMBER_OF_BATCHES_FROM_RS_CONFIG = "cdcTableJdbcConfigBean.numberOfBatchesFromRs";

   public CDCTableJdbcConfigBean() {
      this.unknownTypeAction = UnknownTypeAction.STOP_PIPELINE;
      this.automaticallyResetOffsetAfterCleanup = false;
   }

   public List validateConfigs(PushSource.Context context, List issues) {
      if (this.tableConfigs.isEmpty()) {
         LOG.error(ErrorLogFormatter.formatError(JdbcInitErrors.JDBC_INIT_04, new Object[0]));
         issues.add(context.createConfigIssue(com.streamsets.pipeline.stage.origin.jdbc.table.Groups.TABLE.name(), "cdcTableJdbcConfigBean.tableConfigs", JdbcInitErrors.JDBC_INIT_04, new Object[0]));
      }

      if (this.batchTableStrategy == BatchTableStrategy.SWITCH_TABLES && this.numberOfBatchesFromRs == 0) {
         issues.add(context.createConfigIssue(com.streamsets.pipeline.stage.origin.jdbc.table.Groups.JDBC.name(), "cdcTableJdbcConfigBean.numberOfBatchesFromRs", JdbcInitErrors.JDBC_INIT_28, new Object[0]));
      }

      return issues;
   }
}
