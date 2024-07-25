package com.streamsets.pipeline.stage.destination;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeUnitEL;
import com.streamsets.pipeline.lib.errordetailsretriever.DatabricksErrorCodeRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.common.deltalake.DatabricksDeltaLakeConnection;
import com.streamsets.pipeline.stage.config.HikariDataSourceBuilder;
import com.streamsets.pipeline.stage.destination.definitions.JdbcTableDefStore;
import com.streamsets.pipeline.stage.destination.definitions.PrimaryKeyInformationLocation;
import com.streamsets.pipeline.stage.destination.triggers.DatabricksCopyIntoGenerator;
import com.streamsets.pipeline.stage.destination.triggers.DatabricksMergeGenerator;
import com.streamsets.pipeline.stage.destination.triggers.MergeTrigger;
import com.streamsets.pipeline.stage.destination.utils.PairTableColumn;
import com.streamsets.pipeline.stage.destination.utils.UnityCatalogUtils;
import com.streamsets.stage.config.data.fileformat.FileFormat;
import com.streamsets.stage.config.definitions.BaseDataLoadingConfig;
import com.streamsets.stage.config.definitions.CacheTableDefStore;
import com.streamsets.stage.config.definitions.DataLoadingDestinationConfigs;
import com.streamsets.stage.config.definitions.StageConfigs;
import com.streamsets.stage.config.definitions.TableDefStore;
import com.streamsets.stage.config.definitions.TargetDataConfigs;
import com.streamsets.stage.config.triggers.CopyIntoTrigger;
import com.streamsets.stage.config.triggers.LoadTrigger;
import com.streamsets.stage.config.triggers.MergeGenerator;
import com.streamsets.stage.config.utils.DataSourceOperator;
import com.streamsets.stage.config.utils.DestinationAvroSchemaSource;
import com.streamsets.stage.config.utils.EntityValidator;
import com.streamsets.stage.config.utils.RecoverableDataSource;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DatabricksDeltaLakeDestinationConfig extends BaseDataLoadingConfig implements DataLoadingDestinationConfigs {
   private static final Logger LOG = LoggerFactory.getLogger(DatabricksDeltaLakeDestinationConfig.class);
   static final String BASE_DESTINATION_CONFIG_PATH = "config.destinationConfig";
   private static final String CDC_DATA_CONFIG = "config.data.cdcData";
   private static final String AVRO_SCHEMA_SOURCE_PATH = "config.data.avroSchemaSource";
   private static final String ALWAYS_CREATE_STRING_COLUMNS_PATH = "config.data.alwaysCreateStringColumns";
   private static final String TABLE_NAME_PATH = "config.destinationConfig.table";
   private static final String QUERIES_PER_SECOND_PATH = "config.destinationConfig.queriesPerSecond";
   private static final String QUERY_MAX_WAIT_TIME_PATH = "config.destinationConfig.queryMaxWaitTime";
   private static final String MAX_NUM_RETRIES_PATH = "config.destinationConfig.maxNumberOfRetries";
   private static final String RETRY_INTERVAL_PATH = "config.destinationConfig.retryInterval";
   private static final String MAX_CONNECTION_THREADS_PATH = "config.destinationConfig.connectionPoolSize";
   static final String PARTITION_TABLE_PATH = "config.destinationConfig.partitionColumnsList";
   static final String TABLE_AUTO_CREATE_PATH = "config.destinationConfig.tableAutoCreate";
   static final String CONNECTION_STRING_PATH = "config.destinationConfig.connection.connectionString";
   private static final int MIN_QUERIES_PER_SECOND = 0;
   private static final int MIN_QUERY_MAX_WAIT_TIME = 0;
   private static final int MIN_MAXIMUM_NUMBER_OF_RETRIES = 1;
   private static final int MIN_RETRY_INTERVAL = 0;
   private static final int MIN_MAX_CONNECTION_THREADS = 0;
   private final Map partitionColumnsMap = new HashMap();
   private final Properties stageDriverProperties = new Properties();
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_DATABRICKS_DELTA_LAKE",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "DESTINATION",
      displayPosition = -500
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      groups = {"DESTINATION"},
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public DatabricksDeltaLakeConnection connection = new DatabricksDeltaLakeConnection();
   @ConfigDef(
      required = false,
      displayMode = DisplayMode.ADVANCED,
      type = Type.MODEL,
      label = "Connection Properties",
      displayPosition = 300,
      group = "DESTINATION"
   )
   @ListBeanModel
   public List connectionProperties = new ArrayList();
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Table Name",
      description = "Table to write data to, entered in the following format: <database_name>.<table_name>. Enter just the table name to write to the default delta database.",
      displayPosition = 110,
      group = "DESTINATION",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public String table;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Table Location path",
      description = "The Table location path, specified as a path on DBFS or specified the external location for Unity Catalog. The Table Name value is added as a subdirectory to create the final table location.",
      displayPosition = 216,
      group = "DESTINATION",
      evaluation = Evaluation.IMPLICIT,
      dependencies = {@Dependency(
   configName = "tableAutoCreate",
   triggeredByValues = {"true"}
)}
   )
   public String location;
   @ConfigDef(
      required = false,
      defaultValue = "true",
      type = Type.BOOLEAN,
      label = "Auto Create Table",
      description = "Creates new tables in the database as needed",
      displayPosition = 215,
      group = "DESTINATION",
      dependencies = {@Dependency(
   configName = "^config.data.dataDriftEnabled",
   triggeredByValues = {"true"}
)}
   )
   public boolean tableAutoCreate;
   @ConfigDef(
      required = false,
      defaultValue = "false",
      type = Type.BOOLEAN,
      label = "Partition Table",
      description = "Creates table partitions based on the specified columns",
      displayPosition = 216,
      group = "DESTINATION",
      dependencies = {@Dependency(
   configName = "tableAutoCreate",
   triggeredByValues = {"true"}
)}
   )
   public boolean partitionTable;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Partition Columns",
      description = "Partition columns for the created tables",
      displayPosition = 217,
      group = "DESTINATION",
      dependencies = {@Dependency(
   configName = "partitionTable",
   triggeredByValues = {"true"}
)}
   )
   @ListBeanModel
   public List partitionColumnsList = new ArrayList();
   @ConfigDef(
      required = true,
      displayMode = DisplayMode.ADVANCED,
      type = Type.NUMBER,
      label = "Queries Per Second",
      description = "Number of queries that can be run per second. Set to zero for no limit.",
      defaultValue = "0",
      displayPosition = 350,
      group = "DESTINATION",
      min = 0L,
      max = 2147483647L
   )
   public int queriesPerSecond;
   @ConfigDef(
      required = true,
      displayMode = DisplayMode.ADVANCED,
      type = Type.NUMBER,
      label = "Query Maximum Wait Time (secs)",
      description = "Time to wait for a query to finish before timing out. Set to zero for no limit",
      defaultValue = "0",
      displayPosition = 355,
      group = "DESTINATION",
      elDefs = {TimeUnitEL.class},
      min = 0L,
      max = 2147483647L
   )
   public int queryMaxWaitTime;
   @ConfigDef(
      required = true,
      displayMode = DisplayMode.ADVANCED,
      type = Type.NUMBER,
      label = "Maximum Number of Retries",
      description = "Number of retries available per query executed",
      defaultValue = "1",
      displayPosition = 360,
      group = "DESTINATION",
      min = 1L,
      max = 2147483647L
   )
   public int maxNumberOfRetries;
   @ConfigDef(
      required = true,
      displayMode = DisplayMode.ADVANCED,
      type = Type.NUMBER,
      label = "Retry Interval (secs)",
      description = "Time to wait before retrying a query",
      defaultValue = "10",
      displayPosition = 365,
      group = "DESTINATION",
      elDefs = {TimeUnitEL.class},
      min = 0L,
      max = 2147483647L
   )
   public int retryInterval;
   private StageConfigs stage;
   private Target.Context context;
   private DeltaLakeDataConfig dataConfigs;
   private DatabricksDeltaLakeConfigContext databricksDeltaLakeConfigContext;
   private boolean isTableElVar;
   private boolean isUnityCatalogLocation = false;
   private String normalizedTableName;

   public String getLocation() {
      String locationName = this.location;
      if (StringUtils.isNotBlank(locationName) && !locationName.endsWith("/")) {
         locationName = locationName.concat("/");
      }

      return locationName;
   }

   public String getDatabase() {
      return "";
   }

   public String getSchema() {
      return "";
   }

   public String getTableName() {
      return this.table;
   }

   public String getRegionId() {
      return "";
   }

   public FileFormat getFileFormat() {
      return this.dataConfigs.getFileFormat();
   }

   public boolean isTableAutoCreate() {
      return this.tableAutoCreate;
   }

   public String getNormalizedTableName() {
      return this.normalizedTableName;
   }

   public boolean isPartitionTable() {
      return this.partitionTable;
   }

   public List getPartitionColumnsList() {
      return this.partitionColumnsList;
   }

   public Map getPartitionColumnsMap() {
      return this.partitionColumnsMap;
   }

   public String getStageUrl() {
      return this.stage.getStageUrl();
   }

   public boolean isTableElVar() {
      return this.isTableElVar;
   }

   public int getNumThreads() {
      return this.isTableElVar() ? this.connectionPoolSize : 1;
   }

   public boolean isUnityCatalogLocation() {
      return this.isUnityCatalogLocation;
   }

   public void addStageDriverProperties(Map properties) {
      this.stageDriverProperties.putAll(properties);
   }

   private String normalizeTableName() {
      if (this.isTableElVar()) {
         this.normalizedTableName = this.getTableName();
      } else {
         String tableToRet = this.getTableName();
         tableToRet = tableToRet.startsWith("\"") ? tableToRet.substring(1) : tableToRet;
         tableToRet = tableToRet.endsWith("\"") ? tableToRet.substring(0, tableToRet.length() - 1) : tableToRet;
         this.normalizedTableName = tableToRet;
      }

      return this.getNormalizedTableName();
   }

   public List init(Target.Context context, DeltaLakeDataConfig dataConfigs) {
      this.context = context;
      this.dataConfigs = dataConfigs;
      List issues = new ArrayList();
      if (this.queriesPerSecond < 0) {
         issues.add(context.createConfigIssue(Groups.DESTINATION.name(), "config.destinationConfig.queriesPerSecond", DatabricksErrors.DELTA_LAKE_56, new Object[]{"Queries Per Second", 0, this.queriesPerSecond}));
      }

      if (this.queryMaxWaitTime < 0) {
         issues.add(context.createConfigIssue(Groups.DESTINATION.name(), "config.destinationConfig.queryMaxWaitTime", DatabricksErrors.DELTA_LAKE_56, new Object[]{"Query Maximum Wait Time (secs)", 0, this.queryMaxWaitTime}));
      }

      if (this.maxNumberOfRetries < 1) {
         issues.add(context.createConfigIssue(Groups.DESTINATION.name(), "config.destinationConfig.maxNumberOfRetries", DatabricksErrors.DELTA_LAKE_56, new Object[]{"Maximum Number of Retries", 1, this.maxNumberOfRetries}));
      }

      if (this.retryInterval < 0) {
         issues.add(context.createConfigIssue(Groups.DESTINATION.name(), "config.destinationConfig.retryInterval", DatabricksErrors.DELTA_LAKE_56, new Object[]{"Retry Interval (secs)", 0, this.retryInterval}));
      }

      if (this.connectionPoolSize < 0) {
         issues.add(context.createConfigIssue(Groups.DESTINATION.name(), "config.destinationConfig.connectionPoolSize", DatabricksErrors.DELTA_LAKE_56, new Object[]{"Maximum Connection Threads", 0, this.connectionPoolSize}));
      }

      if (dataConfigs.isCdcData()) {
         if (context.getExecutionMode() != ExecutionMode.STANDALONE) {
            issues.add(context.createConfigIssue(Groups.DATA.name(), "config.data.cdcData", DatabricksErrors.DELTA_LAKE_05, new Object[0]));
         }

         if (context.getRunnerId() > 0) {
            issues.add(context.createConfigIssue(Groups.DATA.name(), "config.data.cdcData", DatabricksErrors.DELTA_LAKE_06, new Object[0]));
         }

         if (dataConfigs.getFileFormat().equals(FileFormat.AVRO)) {
            issues.add(context.createConfigIssue(Groups.DATA.name(), "config.data.cdcData", DatabricksErrors.DELTA_LAKE_43, new Object[0]));
         }
      }

      if (dataConfigs.getFileFormat().equals(FileFormat.AVRO) && dataConfigs.isDataDriftEnabled()) {
         if (dataConfigs.getAvroFileFormatConfig().getAvroSchemaSource().equals(DestinationAvroSchemaSource.INLINE)) {
            issues.add(context.createConfigIssue(Groups.DATA.name(), "config.data.avroSchemaSource", DatabricksErrors.DELTA_LAKE_44, new Object[0]));
         }

         if (dataConfigs.isAlwaysCreateVarcharColumns()) {
            issues.add(context.createConfigIssue(Groups.DATA.name(), "config.data.alwaysCreateStringColumns", DatabricksErrors.DELTA_LAKE_45, new Object[0]));
         }
      }

      if (context.getRunnerId() == 0) {
         RecoverableDataSource dataSource = null;
         DataSourceOperator dataSourceOperator = null;
         DatabricksDeltaLakeConfigContext.Builder databricksDeltaLakeConfigContextBuilder = DatabricksDeltaLakeConfigContext.builder();
         this.isTableElVar = EntityValidator.validateElVar(this.getTableName());
         context.getStageRunnerSharedMap().put("destinationConfig.isTableElVar", this.isTableElVar);
         context.getStageRunnerSharedMap().put("destinationConfig.normalizedTable", this.normalizeTableName());
         if (issues.isEmpty()) {
            try {
               dataSource = (new HikariDataSourceBuilder()).setContext(context).setDatabricksDeltaLakeConnection(this.connection).setConnectionProperties(this.connectionProperties).setStageDriverProperties(this.stageDriverProperties).setConnectionPoolSize(this.connectionPoolSize).build();
               dataSourceOperator = (new DataSourceOperator.Builder()).setContext(context).setDataSource(dataSource).setQueriesPerSecond(this.queriesPerSecond).setQueryMaxWaitTime(this.queryMaxWaitTime).setQueryMaxRetries(this.maxNumberOfRetries).setQueryRetryInterval(this.retryInterval).build();
               databricksDeltaLakeConfigContextBuilder.setDataSourceOperator(dataSourceOperator);
            } catch (Exception var11) {
               String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var11);
               ErrorCode errorCode = DatabricksErrorCodeRetriever.getInstance().getErrorCodeFromException(var11);
               LOG.error(ErrorLogFormatter.formatException(errorCode, var11, new Object[]{errorInformation}));
               issues.add(context.createConfigIssue(Groups.DESTINATION.name(), "config.destinationConfig.connection.connectionString", errorCode, new Object[]{errorInformation, var11}));
            }
         }

         if (issues.isEmpty()) {
            issues.addAll(dataConfigs.getPKInformation(context, dataSource));
         }

         if (issues.isEmpty()) {
            if (!this.isTableElVar()) {
               this.checkIfIsDeltaTable(dataSource, issues);
               if (dataConfigs.cdcData && dataConfigs.pkLocation.equals(PrimaryKeyInformationLocation.TABLE) && !dataConfigs.getCdcKeyColumnsAllTables().containsKey(this.getTableName()) && !dataConfigs.getCdcKeyColumnsAllTables().containsKey(this.getNormalizedTableName())) {
                  issues.add(context.createConfigIssue(Groups.DATA.name(), "config.data.tableKeyBeans", DatabricksErrors.DELTA_LAKE_60, new Object[]{this.getTableName()}));
               }
            }

            if (this.isPartitionTable() && this.isTableAutoCreate()) {
               issues.addAll(this.validatePartitionsColumns(context));
            }

            if (issues.isEmpty()) {
               TableDefStore tableDefStore = new CacheTableDefStore(JdbcTableDefStore.builder().setDataSourceOperator(dataSourceOperator).setDatabase(this.getDatabase()).setSchema(this.getSchema()).setTableAutoCreate(this.isTableAutoCreate()).setUpperCaseSchema(dataConfigs.isUpperCaseSchema()).setLocation(this.getLocation()).setPartitionColumns(this.getPartitionColumnsMap()).build());
               databricksDeltaLakeConfigContextBuilder.setTableDefStore(tableDefStore);
               if (!this.isTableAutoCreate() && !this.isTableElVar()) {
                  try {
                     tableDefStore.get(this.getNormalizedTableName());
                  } catch (StageException var10) {
                     issues.add(context.createConfigIssue(Groups.DESTINATION.name(), null, var10.getErrorCode(), var10.getParams()));
                  }
               }
            }
         }

         if (issues.isEmpty()) {
            this.databricksDeltaLakeConfigContext = databricksDeltaLakeConfigContextBuilder.build();
            context.getStageRunnerSharedMap().put(DatabricksDeltaLakeConfigContext.class.getName(), this.databricksDeltaLakeConfigContext);
            context.getStageRunnerSharedMap().put("destinationConfig.tableAutoCreate", this.tableAutoCreate);
         }
      } else {
         this.databricksDeltaLakeConfigContext = (DatabricksDeltaLakeConfigContext)context.getStageRunnerSharedMap().get(DatabricksDeltaLakeConfigContext.class.getName());
         if (this.databricksDeltaLakeConfigContext == null) {
            issues.add(context.createConfigIssue(Groups.DESTINATION.name(), null, DatabricksErrors.DELTA_LAKE_09, new Object[0]));
         } else {
            this.isTableElVar = (Boolean)context.getStageRunnerSharedMap().get("destinationConfig.isTableElVar");
            this.normalizedTableName = (String)context.getStageRunnerSharedMap().get("destinationConfig.normalizedTable");
            this.tableAutoCreate = (Boolean)context.getStageRunnerSharedMap().get("destinationConfig.tableAutoCreate");
         }
      }

      this.isUnityCatalogLocation = UnityCatalogUtils.isUnityCatalogValidLocation(this.location);
      if (this.isUnityCatalogLocation() && !this.isTableElVar() && !UnityCatalogUtils.isUnityCatalogValidTableName(this.table)) {
         issues.add(context.createConfigIssue(Groups.DESTINATION.name(), "config.destinationConfig.table", DatabricksErrors.DELTA_LAKE_46, new Object[0]));
      }

      return issues;
   }

   @VisibleForTesting
   List validatePartitionsColumns(Target.Context context) {
      List issues = new ArrayList();
      if (this.getPartitionColumnsList().isEmpty()) {
         issues.add(context.createConfigIssue(Groups.DESTINATION.name(), "config.destinationConfig.partitionColumnsList", DatabricksErrors.DELTA_LAKE_40, new Object[0]));
      } else {
         Iterator var3 = this.getPartitionColumnsList().iterator();

         while(var3.hasNext()) {
            PairTableColumn element = (PairTableColumn)var3.next();
            this.getPartitionColumnsMap().put(element.tableName, element.columnName);
         }

         if (!this.isTableElVar() && !this.getPartitionColumnsMap().containsKey(this.getNormalizedTableName())) {
            issues.add(context.createConfigIssue(Groups.DESTINATION.name(), "config.destinationConfig.partitionColumnsList", DatabricksErrors.DELTA_LAKE_41, new Object[]{this.getNormalizedTableName()}));
         } else if (this.isTableElVar()) {
            String elVarToken = this.getNormalizedTableName().substring(2, this.getNormalizedTableName().length() - 1);
            if (this.getPartitionColumnsMap().containsKey(elVarToken)) {
               this.getPartitionColumnsMap().put("streamsets_default_partition_column_for_EL_tables", (String)this.getPartitionColumnsMap().get(elVarToken));
               this.getPartitionColumnsMap().remove(elVarToken);
            } else if (this.getPartitionColumnsMap().containsKey("*")) {
               this.getPartitionColumnsMap().put("streamsets_default_partition_column_for_EL_tables", (String)this.getPartitionColumnsMap().get("*"));
               this.getPartitionColumnsMap().remove("*");
            }
         }
      }

      return issues;
   }

   private void checkIfIsDeltaTable(HikariDataSource dataSource, List issues) {
      if (this.checkIfTableExists(dataSource, issues)) {
         try {
            Connection dbConnection = dataSource.getConnection();

            try {
               Statement statement = dbConnection.createStatement();

               try {
                  try {
                     statement.executeQuery(String.format("SELECT * FROM %s VERSION AS OF 0", this.getNormalizedTableName()));
                  } catch (SQLException var9) {
                     LOG.error(ErrorLogFormatter.formatError(DatabricksErrors.DELTA_LAKE_07, new Object[]{this.getNormalizedTableName()}));
                     issues.add(this.context.createConfigIssue(Groups.DESTINATION.name(), "config.destinationConfig.table", DatabricksErrors.DELTA_LAKE_07, new Object[]{this.getNormalizedTableName()}));
                  }
               } catch (Throwable var10) {
                  if (statement != null) {
                     try {
                        statement.close();
                     } catch (Throwable var8) {
                        var10.addSuppressed(var8);
                     }
                  }

                  throw var10;
               }

               if (statement != null) {
                  statement.close();
               }
            } catch (Throwable var11) {
               if (dbConnection != null) {
                  try {
                     dbConnection.close();
                  } catch (Throwable var7) {
                     var11.addSuppressed(var7);
                  }
               }

               throw var11;
            }

            if (dbConnection != null) {
               dbConnection.close();
            }
         } catch (SQLException var12) {
            ErrorCode errorCode = DatabricksErrorCodeRetriever.getInstance().getErrorCodeFromException(var12);
            String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var12);
            LOG.error(ErrorLogFormatter.formatException(errorCode, var12, new Object[]{errorInformation}));
            issues.add(this.context.createConfigIssue(Groups.DESTINATION.name(), null, errorCode, new Object[]{errorInformation}));
         }
      }

   }

   private boolean checkIfTableExists(HikariDataSource dataSource, List issues) {
      boolean exists = false;

      try {
         Connection dbConnection = dataSource.getConnection();

         try {
            Statement statement = dbConnection.createStatement();

            try {
               try {
                  statement.executeQuery(String.format("DESCRIBE TABLE %s", this.getNormalizedTableName()));
                  exists = true;
                  this.tableAutoCreate = false;
               } catch (SQLException var10) {
                  if (!this.isTableAutoCreate()) {
                     LOG.debug(ErrorLogFormatter.formatError(DatabricksErrors.DELTA_LAKE_15, new Object[]{this.getNormalizedTableName()}));
                     issues.add(this.context.createConfigIssue(Groups.DESTINATION.name(), "config.destinationConfig.table", DatabricksErrors.DELTA_LAKE_15, new Object[]{this.getNormalizedTableName()}));
                  }
               }
            } catch (Throwable var11) {
               if (statement != null) {
                  try {
                     statement.close();
                  } catch (Throwable var9) {
                     var11.addSuppressed(var9);
                  }
               }

               throw var11;
            }

            if (statement != null) {
               statement.close();
            }
         } catch (Throwable var12) {
            if (dbConnection != null) {
               try {
                  dbConnection.close();
               } catch (Throwable var8) {
                  var12.addSuppressed(var8);
               }
            }

            throw var12;
         }

         if (dbConnection != null) {
            dbConnection.close();
         }
      } catch (SQLException var13) {
         ErrorCode errorCode = DatabricksErrorCodeRetriever.getInstance().getErrorCodeFromException(var13);
         String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var13);
         LOG.error(ErrorLogFormatter.formatException(errorCode, var13, new Object[]{errorInformation}));
         issues.add(this.context.createConfigIssue(Groups.DESTINATION.name(), null, errorCode, new Object[]{errorInformation}));
      }

      return exists;
   }

   public void destroy() {
      if (this.context != null && this.context.getRunnerId() == 0) {
         if (this.databricksDeltaLakeConfigContext != null && this.databricksDeltaLakeConfigContext.getDataSourceOperator() != null) {
            this.databricksDeltaLakeConfigContext.getDataSourceOperator().terminate();
         }

         this.databricksDeltaLakeConfigContext = null;
      }

   }

   public TableDefStore getTableDefStore() {
      return this.databricksDeltaLakeConfigContext.getTableDefStore();
   }

   protected MergeTrigger getMergeTrigger(TargetDataConfigs dataConfigs) {
      MergeGenerator mergeGenerator = DatabricksMergeGenerator.builder().setDataLoadingConfigs(this).setTablesKeyColumns(dataConfigs.getCdcKeyColumnsAllTables()).build();
      return new MergeTrigger(this.databricksDeltaLakeConfigContext.getDataSourceOperator(), dataConfigs, mergeGenerator, this.getStageUrl(), this.getLocation(), this.isUnityCatalogLocation());
   }

   protected CopyIntoTrigger getCopyIntoTrigger() {
      DatabricksCopyIntoGenerator generator = DatabricksCopyIntoGenerator.builder().setTargetDataConfigs(this.dataConfigs).setStageUrl(this.getStageUrl()).build();
      CopyIntoTrigger.QueryExecutor queryExecutor = (copyIntoSQL) -> {
         return this.databricksDeltaLakeConfigContext.getDataSourceOperator().query(copyIntoSQL).executeWithResultSet();
      };
      return new CopyIntoTrigger(queryExecutor, generator, "rows_loaded");
   }

   public LoadTrigger getLoadTrigger(TargetDataConfigs dataConfigs) {
      return (LoadTrigger)(dataConfigs.isCdcData() ? this.getMergeTrigger(dataConfigs) : this.getCopyIntoTrigger());
   }

   public void setStageInformation(StageConfigs stage) {
      this.stage = stage;
   }
}
