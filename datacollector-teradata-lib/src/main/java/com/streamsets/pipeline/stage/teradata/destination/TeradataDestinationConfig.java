package com.streamsets.pipeline.stage.teradata.destination;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.connection.TeradataConnection;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeUnitEL;
import com.streamsets.pipeline.stage.teradata.destination.definitions.JdbcTableDefStore;
import com.streamsets.pipeline.stage.teradata.destination.definitions.TeradataTargetConfigs;
import com.streamsets.pipeline.stage.teradata.destination.triggers.InsertIntoTrigger;
import com.streamsets.pipeline.stage.teradata.destination.triggers.MergeTrigger;
import com.streamsets.pipeline.stage.teradata.destination.triggers.TeradataMergeGenerator;
import com.streamsets.pipeline.stage.teradata.destination.utils.SqlUtils;
import com.streamsets.pipeline.stage.teradata.lib.HikariDataSourceBuilder;
import com.streamsets.stage.config.data.fileformat.FileFormat;
import com.streamsets.stage.config.definitions.BaseDataLoadingConfig;
import com.streamsets.stage.config.definitions.CacheTableDefStore;
import com.streamsets.stage.config.definitions.StageConfigs;
import com.streamsets.stage.config.definitions.TableDefStore;
import com.streamsets.stage.config.definitions.TargetDataConfigs;
import com.streamsets.stage.config.triggers.LoadTrigger;
import com.streamsets.stage.config.triggers.MergeGenerator;
import com.streamsets.stage.config.utils.DataSourceOperator;
import com.streamsets.stage.config.utils.EntityValidator;
import com.streamsets.stage.config.utils.RecoverableDataSource;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TeradataDestinationConfig extends BaseDataLoadingConfig implements TeradataTargetConfigs {
   private static final Logger LOG = LoggerFactory.getLogger(TeradataDestinationConfig.class);
   private static final String CDC_DATA_CONFIG = "config.data.cdcData";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_TERADATA",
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
   public TeradataConnection connection = new TeradataConnection();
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
      label = "Database",
      displayPosition = 109,
      group = "DESTINATION"
   )
   public String database;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Table",
      displayPosition = 110,
      group = "DESTINATION",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public String table;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.STRING,
      label = "Authorization Database",
      description = "Database of the Authorization to use to access the staging location",
      displayPosition = -900,
      group = "STAGE",
      dependencies = {@Dependency(
   configName = "^config.stageLocation",
   triggeredByValues = {"AWS_S3", "ADLS_GEN2", "BLOB_STORAGE", "GCS"}
)}
   )
   public String authorizationDatabase;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      label = "Authorization Name",
      description = "Name of the Authorization to use to access the staging location",
      displayPosition = -890,
      group = "STAGE",
      dependencies = {@Dependency(
   configName = "^config.stageLocation",
   triggeredByValues = {"AWS_S3", "ADLS_GEN2", "BLOB_STORAGE", "GCS"}
)}
   )
   public String authorizationName;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.NUMBER,
      label = "FastLoad Sessions",
      description = "Number of sessions to configure for FastLoadCSV. Set 0 for no limit.",
      defaultValue = "0",
      displayPosition = -880,
      group = "STAGE",
      min = 0L,
      max = 2147483647L,
      dependencies = {@Dependency(
   configName = "^config.stageLocation",
   triggeredByValues = {"LOCAL"}
)}
   )
   public int fastLoadSessions;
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
   private TeradataDataConfig dataConfigs;
   private boolean isTableElVar;
   private String normalizedTableName;
   private TeradataContext teradataContext;

   public String getDatabase() {
      return this.database;
   }

   public String getTableName() {
      return this.table;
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

   public String getStageUrl() {
      return this.stage.getStageUrl();
   }

   public boolean isTableElVar() {
      return this.isTableElVar;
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

   public List init(Target.Context context, TeradataDataConfig dataConfigs, StageLocation stageLocation) {
      this.context = context;
      this.dataConfigs = dataConfigs;
      List issues = new ArrayList();
      if (dataConfigs.isCdcData()) {
         if (context.getExecutionMode() != ExecutionMode.STANDALONE) {
            issues.add(context.createConfigIssue(Groups.DATA.name(), "config.data.cdcData", Errors.TERADATA_05, new Object[0]));
         }

         if (context.getRunnerId() > 0) {
            issues.add(context.createConfigIssue(Groups.DATA.name(), "config.data.cdcData", Errors.TERADATA_06, new Object[0]));
         }
      }

      if (context.getRunnerId() == 0) {
         TeradataContext.Builder teradataConfigContextBuilder = TeradataContext.builder();
         RecoverableDataSource dataSource = null;
         DataSourceOperator dataSourceOperator = null;
         DataSourceOperator fastLoadDataSourceOperator = null;
         this.isTableElVar = EntityValidator.validateElVar(this.getTableName());
         teradataConfigContextBuilder.setIsTableElVar(this.isTableElVar).setNormalizedTableName(this.normalizeTableName());
         if (issues.isEmpty()) {
            try {
               dataSource = (new HikariDataSourceBuilder()).setContext(context).setConnectionString(this.connection.connectionString).setTeradataConnection(this.connection).setConnectionProperties(this.connectionProperties).setConnectionPoolSize(this.connectionPoolSize).build();
               dataSourceOperator = (new DataSourceOperator.Builder()).setContext(context).setDataSource(dataSource).setQueriesPerSecond(this.queriesPerSecond).setQueryMaxWaitTime(this.queryMaxWaitTime).setQueryMaxRetries(this.maxNumberOfRetries).setQueryRetryInterval(this.retryInterval).build();
               teradataConfigContextBuilder.setDataSourceOperator(dataSourceOperator);
            } catch (Exception var13) {
               issues.add(context.createConfigIssue(Groups.DESTINATION.name(), null, Errors.TERADATA_01, new Object[]{var13}));
            }
         }

         if (issues.isEmpty() && stageLocation == StageLocation.LOCAL) {
            teradataConfigContextBuilder.setEnableFastLoad(true);

            try {
               RecoverableDataSource fastLoadDataSource = (new HikariDataSourceBuilder()).setContext(context).setConnectionString(SqlUtils.prepareFastLoadConnectionString(this.connection.connectionString, this.fastLoadSessions)).setTeradataConnection(this.connection).setConnectionProperties(this.connectionProperties).setConnectionPoolSize(this.connectionPoolSize).build();
               fastLoadDataSourceOperator = (new DataSourceOperator.Builder()).setContext(context).setDataSource(fastLoadDataSource).setQueriesPerSecond(this.queriesPerSecond).setQueryMaxWaitTime(this.queryMaxWaitTime).setQueryMaxRetries(this.maxNumberOfRetries).setQueryRetryInterval(this.retryInterval).build();
               teradataConfigContextBuilder.setFastLoadOperator(fastLoadDataSourceOperator);
            } catch (Exception var12) {
               issues.add(context.createConfigIssue(Groups.DESTINATION.name(), null, Errors.TERADATA_03, new Object[]{var12}));
            }
         }

         if (issues.isEmpty()) {
            issues.addAll(dataConfigs.getPKInformation(context, dataSource));
         }

         if (issues.isEmpty()) {
            TableDefStore tableDefStore = new CacheTableDefStore(JdbcTableDefStore.builder().setDataSourceOperator(dataSourceOperator).setDatabase(this.getDatabase()).setAutoCreate(this.isTableAutoCreate()).setDataDriftEnabled(dataConfigs.isDataDriftEnabled()).setUpperCaseSchema(dataConfigs.isUpperCaseSchema()).build());
            teradataConfigContextBuilder.setTableDefStore(tableDefStore);
            if (!this.isTableAutoCreate() && !this.isTableElVar()) {
               try {
                  tableDefStore.get(this.getNormalizedTableName());
               } catch (StageException var11) {
                  issues.add(context.createConfigIssue(Groups.DESTINATION.name(), null, Errors.TERADATA_02, new Object[]{var11}));
               }
            }
         }

         if (issues.isEmpty()) {
            teradataConfigContextBuilder.setIsTableAutoCreate(this.tableAutoCreate).setAuthorizationDatabase(StringUtils.isEmpty(this.authorizationDatabase) ? this.database : this.authorizationDatabase).setAuthorizationName(this.authorizationName).setIsCdcData(dataConfigs.isCdcData()).setFileFormat(this.getFileFormat()).setFileFormatConfig(dataConfigs.getFileFormatConfig());
            this.teradataContext = teradataConfigContextBuilder.build();
            context.getStageRunnerSharedMap().put(TeradataContext.class.getName(), this.teradataContext);
         }
      } else {
         this.teradataContext = (TeradataContext)context.getStageRunnerSharedMap().get(TeradataContext.class.getName());
         if (this.teradataContext == null) {
            issues.add(context.createConfigIssue(Groups.DESTINATION.name(), null, Errors.TERADATA_09, new Object[]{"Configuration Context"}));
         }
      }

      if (issues.isEmpty()) {
         this.isTableElVar = this.teradataContext.isTableElVar();
         this.normalizedTableName = this.teradataContext.getNormalizedTableName();
         this.tableAutoCreate = this.teradataContext.isTableAutoCreate();
      }

      return issues;
   }

   public void destroy() {
      if (this.context != null && this.context.getRunnerId() == 0 && this.teradataContext != null) {
         if (this.teradataContext.getDataSourceOperator() != null) {
            this.teradataContext.getDataSourceOperator().terminate();
         }

         if (this.teradataContext.getFastLoadOperator() != null) {
            this.teradataContext.getFastLoadOperator().terminate();
         }

         this.teradataContext = null;
      }

   }

   public TableDefStore getTableDefStore() {
      return this.teradataContext.getTableDefStore();
   }

   protected MergeTrigger getMergeTrigger(TargetDataConfigs dataConfigs) {
      MergeGenerator mergeGenerator = TeradataMergeGenerator.builder().setDataLoadingConfigs(this).setTablesKeyColumns(dataConfigs.getCdcKeyColumnsAllTables()).build();
      return new MergeTrigger(this.teradataContext, this.stage, mergeGenerator, this.context.getRunnerId());
   }

   protected LoadTrigger getInsertIntoTrigger() {
      return new InsertIntoTrigger(this.teradataContext, this.stage, this.context.getRunnerId());
   }

   public LoadTrigger getLoadTrigger(TargetDataConfigs dataConfigs) {
      return (LoadTrigger)(dataConfigs.isCdcData() ? this.getMergeTrigger(dataConfigs) : this.getInsertIntoTrigger());
   }

   public void setStageInformation(StageConfigs stage) {
      this.stage = stage;
   }
}
