package com.streamsets.pipeline.stage.origin.jdbc.table;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.TimeZoneChooserValues;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.jdbc.JdbcInitErrors;
import com.streamsets.pipeline.lib.jdbc.UnknownTypeAction;
import com.streamsets.pipeline.lib.jdbc.UnknownTypeActionChooserValues;
import com.streamsets.pipeline.lib.jdbc.multithread.BatchTableStrategy;
import com.streamsets.pipeline.lib.jdbc.multithread.BatchTableStrategyChooserValues;
import com.streamsets.pipeline.lib.jdbc.multithread.DatabaseVendor;
import com.streamsets.pipeline.lib.jdbc.multithread.TableOrderStrategy;
import com.streamsets.pipeline.lib.jdbc.multithread.TableOrderStrategyChooserValues;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TableJdbcConfigBean {
   private static final Logger LOG = LoggerFactory.getLogger(TableJdbcConfigBean.class);
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.MODEL,
      label = "Table Configs",
      displayPosition = 20,
      group = "TABLE"
   )
   @ListBeanModel
   public List tableConfigs;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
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
      displayMode = DisplayMode.ADVANCED,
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
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      defaultValue = "5",
      label = "Maximum Number of Tables",
      description = "Upper limit for number of tables to read from. Set to -1 for a unlimited number of tables",
      displayPosition = 141,
      group = "JDBC",
      min = -1L,
      dependsOn = "batchTableStrategy",
      triggeredByValue = {"SWITCH_TABLES"}
   )
   public int maxNumberOfTables;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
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
      displayMode = DisplayMode.ADVANCED,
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
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      defaultValue = "UTC",
      label = "Data Time Zone",
      description = "Time zone to use to resolve time based expressions",
      displayPosition = 200,
      group = "JDBC"
   )
   @ValueChooserModel(TimeZoneChooserValues.class)
   public String timeZoneID;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      defaultValue = "NONE",
      label = "Quote Character",
      description = "Determines the quote character to be used on table / schema / column names during query.",
      displayPosition = 205,
      group = "JDBC"
   )
   @ValueChooserModel(QuoteCharChooserValues.class)
   public QuoteChar quoteChar;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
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
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.BOOLEAN,
      label = "Create JDBC Header Attributes",
      description = "Generates record header attributes that provide additional details about source data, such as the original data type or source table name.",
      defaultValue = "true",
      displayPosition = 220,
      group = "ADVANCED"
   )
   public boolean createJDBCHeaders = true;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      label = "On Unknown Type",
      description = "Action that should be performed when an unknown type is detected in the result set.",
      defaultValue = "STOP_PIPELINE",
      displayPosition = 230,
      group = "ADVANCED"
   )
   @ValueChooserModel(UnknownTypeActionChooserValues.class)
   public UnknownTypeAction unknownTypeAction;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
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
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Query Timeout (seconds)",
      description = "Maximum time to wait for a query to complete. Use 0 for no timeout.",
      min = 0L,
      defaultValue = "60",
      displayPosition = 230,
      group = "JDBC"
   )
   public int queryTimeout;
   public static final String TABLE_JDBC_CONFIG_BEAN_PREFIX = "tableJdbcConfigBean.";
   public static final String TABLE_CONFIG = "tableJdbcConfigBean.tableConfigs";
   public static final String BATCHES_FROM_THE_RESULT_SET = "tableJdbcConfigBean.numberOfBatchesFromRs";
   public static final String NUMBER_OF_THREADS = "tableJdbcConfigBean.numberOfThreads";
   public static final String QUOTE_CHAR = "tableJdbcConfigBean.quoteChar";

   public TableJdbcConfigBean() {
      this.unknownTypeAction = UnknownTypeAction.STOP_PIPELINE;
   }

   public List validateConfigs(PushSource.Context context, DatabaseVendor vendor, List issues) {
      if (this.getTableConfigs().isEmpty()) {
         LOG.error(ErrorLogFormatter.formatError(JdbcInitErrors.JDBC_INIT_04, new Object[0]));
         issues.add(context.createConfigIssue(Groups.TABLE.name(), "tableJdbcConfigBean.tableConfigs", JdbcInitErrors.JDBC_INIT_04, new Object[0]));
      }

      if (this.batchTableStrategy == BatchTableStrategy.SWITCH_TABLES && this.numberOfBatchesFromRs == 0) {
         issues.add(context.createConfigIssue(Groups.JDBC.name(), "tableJdbcConfigBean.numberOfBatchesFromRs", JdbcInitErrors.JDBC_INIT_28, new Object[0]));
      }

      if (!vendor.validQuoteCharacter(this.quoteChar.getLabel())) {
         issues.add(context.createConfigIssue(Groups.JDBC.name(), "tableJdbcConfigBean.quoteChar", JdbcInitErrors.JDBC_INIT_42, new Object[]{this.quoteChar.getLabel()}));
      }

      return issues;
   }

   public List getTableConfigs() {
      return this.tableConfigs;
   }
}
