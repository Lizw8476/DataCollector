package com.streamsets.pipeline.stage.conf.datawarehouse;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableSet;
import com.microsoft.sqlserver.jdbc.SQLServerDataSource;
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
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.datawarehouse.error.AzureDataWarehouseErrors;
import com.streamsets.pipeline.lib.datawarehouse.sql.LoadTrigger;
import com.streamsets.pipeline.lib.datawarehouse.sql.SqlSchemaUtils;
import com.streamsets.pipeline.lib.datawarehouse.sql.copy.CopyIntoGenerator;
import com.streamsets.pipeline.lib.datawarehouse.sql.copy.CopyIntoTrigger;
import com.streamsets.pipeline.lib.datawarehouse.sql.merge.MergeGenerator;
import com.streamsets.pipeline.lib.datawarehouse.sql.merge.MergeTrigger;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.ColumnDef;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.TableDef;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.store.CacheTableDefStore;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.store.JdbcTableDefStore;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.store.TableDefStore;
import com.streamsets.pipeline.stage.common.synapse.AzureSynapseAuthMethod;
import com.streamsets.pipeline.stage.common.synapse.AzureSynapseConnection;
import com.streamsets.pipeline.stage.conf.datalake.AzureStageConfig;
import com.streamsets.pipeline.stage.conf.datalake.StagingToDwhConfig;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.util.PropertyElf;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class AzureDataWarehouseConfig implements AzureDataWarehouseConfigs {
   private static final Logger LOG = LoggerFactory.getLogger(AzureDataWarehouseConfig.class);
   private static final String CONFIG_SERVER = "config.dataWarehouseConfig.server";
   private static final String CONFIG_DATABASE = "config.dataWarehouseConfig.database";
   private static final String CONFIG_LOGIN = "config.dataWarehouseConfig.authMethod";
   private static final String INVALID_SERVER = "08S01";
   private static final String LOGIN_FAILED = "S0001";
   private static final String INVALID_DATABASE = "S0002";
   private static final String APPLICATION_NAME = "StreamSets";
   private static final int DATABASE_PAUSED_ERROR_CODE = 40892;
   private static final String SQL_PASSWORD = "SqlPassword";
   private static final String ACTIVE_DIRECTORY_PASSWORD = "ActiveDirectoryPassword";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_AZURE_SYNAPSE",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "#0",
      displayPosition = -500
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String connectionSelection = "MANUAL";
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "connectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public AzureSynapseConnection connection;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      label = "Database",
      displayPosition = 40,
      group = "DATA_WAREHOUSE_CONNECTION"
   )
   public String database;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.MODEL,
      defaultValue = "[]",
      label = "Additional Connection Properties",
      description = "Additional properties to pass to the underlying driver",
      displayPosition = 70,
      group = "DATA_WAREHOUSE_CONNECTION"
   )
   @ListBeanModel
   public List connectionProperties = new ArrayList();
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      label = "Connection Pool Size",
      description = "Number of connections to create. If set to 0, creates one connection for single-threaded origins or the number of connections that equals the max number of threads for multithreaded pipelines.",
      type = Type.NUMBER,
      defaultValue = "0",
      min = 0L,
      max = 100L,
      displayPosition = 110,
      group = "DATA_WAREHOUSE_CONNECTION"
   )
   public int connectionPoolSize;
   @ConfigDefBean
   public TableConfig tableConfig;
   private Target.Context context;
   private DataConfigs dataConfigs;
   private AzureDataWarehouseConfigContext azureDataWarehouseConfigContext;
   @VisibleForTesting
   public Properties hikariProperties;
   @VisibleForTesting
   public Properties jdbcProperties;

   public String getDatabase() {
      return this.database;
   }

   @VisibleForTesting
   protected void initSqlServerDataSource(SQLServerDataSource sqlServerDataSource) {
      sqlServerDataSource.setDatabaseName(SqlSchemaUtils.getEntityName(this.database, this.tableConfig.caseInsensitive));
      sqlServerDataSource.setApplicationName("StreamSets");
      sqlServerDataSource.setServerName(this.connection.synapseName.get().concat(this.connection.instanceType.getValue()));
      if (AzureSynapseAuthMethod.SQL_SERVER_LOGIN.equals(this.connection.authMethod)) {
         sqlServerDataSource.setUser(this.connection.databaseUser.get());
         sqlServerDataSource.setPassword(this.connection.databasePassword.get());
         sqlServerDataSource.setAuthentication("SqlPassword");
      } else if (AzureSynapseAuthMethod.AZURE_ACTIVE_DIRECTORY.equals(this.connection.authMethod)) {
         sqlServerDataSource.setUser(this.connection.activeDirectoryId.get());
         sqlServerDataSource.setPassword(this.connection.activeDirectoryPassword.get());
         sqlServerDataSource.setAuthentication("ActiveDirectoryPassword");
      }

   }

   private SQLServerDataSource getSqlServerDataSource(List issues) throws StageException {
      SQLServerDataSource sqlServerDataSource = new SQLServerDataSource();
      this.initSqlServerDataSource(sqlServerDataSource);

      try {
         Connection connection = sqlServerDataSource.getConnection();

         try {
            Statement stmt = connection.createStatement();

            try {
               ResultSet rs = stmt.executeQuery("SELECT SUSER_SNAME()");

               try {
                  if (rs.next()) {
                     LOG.debug("You have successfully logged on as: {}", rs.getString(1));
                  }
               } catch (Throwable var11) {
                  if (rs != null) {
                     try {
                        rs.close();
                     } catch (Throwable var10) {
                        var11.addSuppressed(var10);
                     }
                  }

                  throw var11;
               }

               if (rs != null) {
                  rs.close();
               }
            } catch (Throwable var12) {
               if (stmt != null) {
                  try {
                     stmt.close();
                  } catch (Throwable var9) {
                     var12.addSuppressed(var9);
                  }
               }

               throw var12;
            }

            if (stmt != null) {
               stmt.close();
            }
         } catch (Throwable var13) {
            if (connection != null) {
               try {
                  connection.close();
               } catch (Throwable var8) {
                  var13.addSuppressed(var8);
               }
            }

            throw var13;
         }

         if (connection != null) {
            connection.close();
         }
      } catch (SQLException var14) {
         if (var14.getSQLState() != null) {
            switch (var14.getSQLState()) {
               case "08S01":
                  LOG.error(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_51.getMessage(), this.connection.synapseName.get(), var14);
                  issues.add(this.context.createConfigIssue("DATA_WAREHOUSE_CONNECTION", "config.dataWarehouseConfig.server", AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_51, new Object[]{this.connection.synapseName.get(), var14}));
                  break;
               case "S0002":
                  LOG.error(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_52.getMessage(), this.database, var14);
                  issues.add(this.context.createConfigIssue("DATA_WAREHOUSE_CONNECTION", "config.dataWarehouseConfig.database", AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_52, new Object[]{this.database, var14}));
                  break;
               case "S0001":
                  if (var14.getErrorCode() == 40892) {
                     LOG.error(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_53.getMessage());
                     issues.add(this.context.createConfigIssue("DATA_WAREHOUSE_CONNECTION", "config.dataWarehouseConfig.authMethod", AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_53, new Object[]{var14}));
                  } else {
                     LOG.error(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_50.getMessage(), var14);
                     issues.add(this.context.createConfigIssue("DATA_WAREHOUSE_CONNECTION", "config.dataWarehouseConfig.authMethod", AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_50, new Object[]{var14}));
                  }
                  break;
               default:
                  LOG.error(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_08.getMessage(), var14);
                  throw new StageException(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_08, new Object[]{var14});
            }
         }
      }

      return sqlServerDataSource;
   }

   @VisibleForTesting
   public void setProperties(List connectionProperties) {
      this.hikariProperties = new Properties();
      this.jdbcProperties = new Properties();
      Set hikariPropertyNames = ImmutableSet.copyOf(PropertyElf.getPropertyNames(HikariConfig.class));
      Iterator var3 = connectionProperties.iterator();

      while(var3.hasNext()) {
         NamedCredentialValueConfig config = (NamedCredentialValueConfig)var3.next();
         if (hikariPropertyNames.contains(config.name)) {
            this.hikariProperties.setProperty(config.name, config.value.get());
         } else {
            this.jdbcProperties.setProperty(config.name, config.value.get());
         }
      }

   }

   public List init(Target.Context context, DataConfigs dataConfigs) {
      this.context = context;
      this.dataConfigs = dataConfigs;
      List issues = new ArrayList();
      this.tableConfig.init(context, issues);
      if (dataConfigs.isCdcData()) {
         if (context.getExecutionMode() != ExecutionMode.STANDALONE) {
            issues.add(context.createConfigIssue("DATA", "config.dataConfigs.cdcData", AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_20, new Object[0]));
         }

         if (context.getRunnerId() > 0) {
            issues.add(context.createConfigIssue("DATA", "config.dataConfigs.cdcData", AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_21, new Object[0]));
         }
      }

      if (context.getRunnerId() == 0) {
         HikariDataSource dataSource = null;
         AzureDataWarehouseConfigContext.Builder dataWarehouseContextBuilder = AzureDataWarehouseConfigContext.builder();
         if (issues.isEmpty()) {
            try {
               this.setProperties(this.connectionProperties);
               HikariConfig hikariConfig = new HikariConfig(this.hikariProperties);
               hikariConfig.setDataSourceProperties(this.jdbcProperties);
               hikariConfig.setDriverClassName("com.microsoft.sqlserver.jdbc.SQLServerDriver");
               hikariConfig.setDataSource(this.getSqlServerDataSource(issues));
               if (issues.isEmpty()) {
                  if (this.connectionPoolSize == 0) {
                     this.connectionPoolSize = Math.max(context.getRunnerCount(), 1);
                  }

                  LOG.debug("Azure Synapse JDBC connection pool '{}' max connections", this.connectionPoolSize);
                  hikariConfig.setMaximumPoolSize(this.connectionPoolSize);
                  hikariConfig.setMinimumIdle(1);
                  dataSource = new HikariDataSource(hikariConfig);
                  dataWarehouseContextBuilder.setDataSource(dataSource);
               }
            } catch (Exception var9) {
               issues.add(context.createConfigIssue("DATA_WAREHOUSE_CONNECTION", null, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_08, new Object[]{var9}));
            }
         }

         if (dataConfigs.isCdcData()) {
            issues.addAll(dataConfigs.getPKInformation(context));
         }

         List distributionColumns = (List)Arrays.stream(this.tableConfig.getDistributionConfig().getDistributionColumns().split(",")).map(String::trim).collect(Collectors.toList());
         if (this.tableConfig.distributionConfig.shouldWeDistributeTable() && distributionColumns.size() > 8) {
            issues.add(context.createConfigIssue(AzureDataWarehouseGroups.TABLE_DEF.name(), "config.dataWarehouseConfig.tableConfig.distributionConfig.distributionColumns", AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_17, new Object[0]));
         }

         if (issues.isEmpty()) {
            TableDefStore tableDefStore = new CacheTableDefStore(JdbcTableDefStore.builder().setDataSource(dataSource).setDatabase(this.getDatabase()).setCaseInsensitive(this.tableConfig.caseInsensitive).setTableConfig(this.tableConfig).build());
            dataWarehouseContextBuilder.setTableDefStore(tableDefStore);
            if (issues.isEmpty() && !this.tableConfig.isTableElVar() && !this.tableConfig.isSchemaElVar()) {
               TableDef tableDef = tableDefStore.get(this.tableConfig.getTableReference());
               if (!tableDef.getColumns().isEmpty()) {
                  tableDef.setExists(true);
               } else if (!this.tableConfig.isAutoCreateTable()) {
                  LOG.error(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_13.getMessage(), this.tableConfig.getDestinationTable());
                  issues.add(context.createConfigIssue(AzureDataWarehouseGroups.TABLE_DEF.name(), null, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_13, new Object[]{this.tableConfig.getDestinationTable()}));
               }
            }
         }

         if (issues.isEmpty()) {
            ColumnDef.initializeDataTypes(dataConfigs);
         }

         if (issues.isEmpty()) {
            this.azureDataWarehouseConfigContext = dataWarehouseContextBuilder.build();
            context.getStageRunnerSharedMap().put(AzureDataWarehouseConfigContext.class.getName(), this.azureDataWarehouseConfigContext);
         }
      } else {
         this.azureDataWarehouseConfigContext = (AzureDataWarehouseConfigContext)context.getStageRunnerSharedMap().get(AzureDataWarehouseConfigContext.class.getName());
         if (this.azureDataWarehouseConfigContext == null) {
            LOG.error(AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_14.getMessage(), "Azure Synapse Configuration Context");
            issues.add(context.createConfigIssue(AzureDataWarehouseGroups.DATA_WAREHOUSE_CONNECTION.name(), null, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_14, new Object[]{"Azure Synapse Configuration Context"}));
         }
      }

      return issues;
   }

   public void destroy() {
      if (this.context != null && this.context.getRunnerId() == 0) {
         if (this.azureDataWarehouseConfigContext != null && this.azureDataWarehouseConfigContext.getDataSource() != null) {
            this.azureDataWarehouseConfigContext.getDataSource().close();
         }

         this.azureDataWarehouseConfigContext = null;
      }

   }

   protected MergeTrigger getMergeTrigger(AzureStageConfig azureStageConfig, StagingToDwhConfig stagingToDwhConfig) {
      MergeGenerator mergeGenerator = MergeGenerator.builder().setTablesKeyColumns(this.dataConfigs.getCdcKeyColumnsAllTables()).build();
      CopyIntoGenerator copyIntoGenerator = CopyIntoGenerator.builder().setAzureStageConfig(azureStageConfig).setStagingToDwhConfig(stagingToDwhConfig).build();
      return new MergeTrigger(this.azureDataWarehouseConfigContext.getDataSource(), mergeGenerator, copyIntoGenerator);
   }

   protected CopyIntoTrigger getCopyIntoTrigger(AzureStageConfig azureStageConfig, StagingToDwhConfig stagingToDwhConfig) {
      CopyIntoGenerator copyIntoGenerator = CopyIntoGenerator.builder().setAzureStageConfig(azureStageConfig).setStagingToDwhConfig(stagingToDwhConfig).build();
      return new CopyIntoTrigger(this.azureDataWarehouseConfigContext.getDataSource(), copyIntoGenerator);
   }

   public LoadTrigger getLoadTrigger(AzureStageConfig azureStageConfig, StagingToDwhConfig stagingToDwhConfig) {
      return (LoadTrigger)(this.dataConfigs.isCdcData() ? this.getMergeTrigger(azureStageConfig, stagingToDwhConfig) : this.getCopyIntoTrigger(azureStageConfig, stagingToDwhConfig));
   }

   public String getWarehouse() {
      return this.getDatabase();
   }

   public int getNumThreads() {
      return this.connectionPoolSize;
   }

   public TableDefStore getTableDefStore() {
      return this.azureDataWarehouseConfigContext.getTableDefStore();
   }

   public AzureSynapseAuthMethod getAuthMethod() {
      return this.connection.authMethod;
   }

   public boolean isGovernmentAccount() {
      return this.connection.governmentAccount;
   }
}
