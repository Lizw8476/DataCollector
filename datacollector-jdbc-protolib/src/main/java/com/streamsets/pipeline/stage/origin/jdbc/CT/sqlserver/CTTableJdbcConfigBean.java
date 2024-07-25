package com.streamsets.pipeline.stage.origin.jdbc.CT.sqlserver;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.TimeZoneChooserValues;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.jdbc.JdbcInitErrors;
import com.streamsets.pipeline.lib.jdbc.UnknownTypeAction;
import com.streamsets.pipeline.lib.jdbc.UnknownTypeActionChooserValues;
import com.streamsets.pipeline.lib.jdbc.multithread.BatchTableStrategy;
import com.streamsets.pipeline.lib.jdbc.multithread.BatchTableStrategyChooserValues;
import com.streamsets.pipeline.lib.jdbc.multithread.TableOrderStrategy;
import com.streamsets.pipeline.stage.origin.jdbc.CT.TableOrderStrategyChooserValues;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CTTableJdbcConfigBean {
   private static final Logger LOG = LoggerFactory.getLogger(CTTableJdbcConfigBean.class);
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
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Include the latest data in the record",
      displayPosition = 30,
      group = "TABLE"
   )
   public boolean includeJoin;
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
      defaultValue = "UTC",
      label = "Data Time Zone",
      description = "Time zone to use to resolve time based expressions",
      displayPosition = 200,
      group = "JDBC"
   )
   @ValueChooserModel(TimeZoneChooserValues.class)
   public String timeZoneID;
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
      type = Type.MODEL,
      label = "On Unknown Type",
      description = "Action that should be performed when an unknown type is detected in the result set.",
      defaultValue = "STOP_PIPELINE",
      displayPosition = 220,
      group = "ADVANCED"
   )
   @ValueChooserModel(UnknownTypeActionChooserValues.class)
   public UnknownTypeAction unknownTypeAction;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      min = 0L,
      defaultValue = "1000",
      label = "Fetch Size",
      description = "Fetching all the rows for one query might require several hits to the database. This value controls how many hits will be necessary. To improve performance, set it as large as possible; this will imply larger memory usage. If the value specified is zero, then this hint is ignored.",
      displayPosition = 230,
      group = "JDBC"
   )
   public int fetchSize;
   public static final String TABLE_JDBC_CONFIG_BEAN_PREFIX = "ctTableJdbcConfigBean.";
   public static final String TABLE_CONFIG = "ctTableJdbcConfigBean.tableConfigs";
   public static final String NUMBER_OF_BATCHES_FROM_RS_CONFIG = "ctTableJdbcConfigBean.numberOfBatchesFromRs";

   public CTTableJdbcConfigBean() {
      this.unknownTypeAction = UnknownTypeAction.STOP_PIPELINE;
   }

   public List validateConfigs(PushSource.Context context, List issues) {
      if (this.tableConfigs.isEmpty()) {
         LOG.error(ErrorLogFormatter.formatError(JdbcInitErrors.JDBC_INIT_04, new Object[0]));
         issues.add(context.createConfigIssue(com.streamsets.pipeline.stage.origin.jdbc.table.Groups.TABLE.name(), "ctTableJdbcConfigBean.tableConfigs", JdbcInitErrors.JDBC_INIT_04, new Object[0]));
      }

      if (this.batchTableStrategy == BatchTableStrategy.SWITCH_TABLES && this.numberOfBatchesFromRs == 0) {
         issues.add(context.createConfigIssue(com.streamsets.pipeline.stage.origin.jdbc.table.Groups.JDBC.name(), "ctTableJdbcConfigBean.numberOfBatchesFromRs", JdbcInitErrors.JDBC_INIT_28, new Object[0]));
      }

      return issues;
   }
}
