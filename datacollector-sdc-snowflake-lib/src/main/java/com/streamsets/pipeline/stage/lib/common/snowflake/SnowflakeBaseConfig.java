package com.streamsets.pipeline.stage.lib.common.snowflake;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigIssue;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.connection.snowflake.SnowflakeConnection;
import com.streamsets.pipeline.lib.connection.snowflake.utils.ConnectionConfigurationChooser;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.destination.snowflake.SnowflakeOnErrorConfigStage;
import com.streamsets.pipeline.stage.destination.snowflake.StageLocation;
import com.streamsets.pipeline.stage.lib.Errors;
import com.streamsets.pipeline.stage.lib.HikariDataSourceBuilder;
import com.streamsets.pipeline.stage.lib.SnowflakeDataSource;
import com.streamsets.pipeline.stage.lib.common.snowflake.definitions.SnowflakeConfigs;
import com.streamsets.pipeline.stage.lib.common.snowflake.fileformat.FileFormatGenerator;
import com.streamsets.pipeline.stage.lib.common.snowflake.utils.SqlUtils;
import com.streamsets.stage.config.data.fileformat.FileFormat;
import com.streamsets.stage.config.definitions.BaseDataLoadingConfig;
import com.streamsets.stage.config.definitions.CacheTableDefStore;
import com.streamsets.stage.config.definitions.TableDefStore;
import com.streamsets.stage.config.triggers.LoadTrigger;
import com.streamsets.stage.config.utils.DataSourceOperator;
import com.streamsets.stage.config.utils.SqlSchemaUtils;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class SnowflakeBaseConfig extends BaseDataLoadingConfig implements SnowflakeConfigs {
   private static final Logger LOG = LoggerFactory.getLogger(SnowflakeBaseConfig.class);
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_SNOWFLAKE",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "DESTINATION",
      displayPosition = -500
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String snowflakeConnectionSelection = "MANUAL";
   @ConfigDefBean(
      groups = {"DESTINATION"},
      dependencies = {@Dependency(
   configName = "snowflakeConnectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public SnowflakeConnection snowflakeConnection;
   @ConfigDefBean(
      groups = {"TABLE_DEFINITION"}
   )
   public SnowflakeOnErrorConfigStage onErrorConfigStage = new SnowflakeOnErrorConfigStage();
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.STRING,
      label = "Override Warehouse",
      description = "Fill the warehouse in the selected connection or override its value here",
      displayPosition = 80,
      group = "TABLE_DEFINITION",
      dependencies = {@Dependency(
   configName = "snowflakeConnectionSelection",
   triggeredByValues = {"MANUAL"},
   matchValues = false
)}
   )
   public String warehouse;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.STRING,
      label = "Override Database",
      description = "Fill the database in the selected connection or override its value here",
      displayPosition = 90,
      group = "TABLE_DEFINITION",
      dependencies = {@Dependency(
   configName = "snowflakeConnectionSelection",
   triggeredByValues = {"MANUAL"},
   matchValues = false
)}
   )
   public String database;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      type = Type.STRING,
      label = "Override Schema",
      description = "Fill the schema in the selected connection or override its value here",
      displayPosition = 100,
      group = "TABLE_DEFINITION",
      dependencies = {@Dependency(
   configName = "snowflakeConnectionSelection",
   triggeredByValues = {"MANUAL"},
   matchValues = false
)}
   )
   public String schema;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      label = "Stage Database",
      description = "Name of the database where the stage is located. When empty, the database defined on the connection tab is used.",
      displayPosition = 6,
      group = "STAGE"
   )
   public String stageDatabase;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      type = Type.STRING,
      label = "Stage Schema",
      description = "Name of the schema where the stage is located. When empty, the schema defined on the connection tab is used.",
      displayPosition = 7,
      group = "STAGE"
   )
   public String stageSchema;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      label = "Snowflake Stage Name",
      description = "Name of a Snowflake stage associated with the account",
      displayPosition = -900,
      group = "STAGE"
   )
   public String stage;
   protected Stage.Context context;
   protected SnowflakeBaseDataConfig dataConfigs;
   protected String stageUrl;
   protected String stageRegion;
   protected boolean usingTemporaryFileFormat;
   protected SnowflakeConfigContext snowflakeConfigContext;
   protected LoadTrigger pipeTrigger;
   protected StageLocation stageLocation;
   protected boolean tableExists;
   protected String fileFormatName;
   protected SnowflakeDataSource dataSource;
   protected DataSourceOperator dataSourceOperator;
   protected ConnectionConfigurationChooser configChooser;
   private static final String STAGE_INFORMATION_SQL = "select %s from INFORMATION_SCHEMA.STAGES where STAGE_CATALOG = '%s' and STAGE_SCHEMA = '%s' and STAGE_NAME = '%s'";
   private static final String DELETE_FILE_FORMAT_TEMPLATE = "drop file format %s";

   public String getWarehouse() {
      return this.configChooser.getWarehouse(this.warehouse);
   }

   public String getDatabase() {
      return this.configChooser.getDatabase(this.database);
   }

   public String getSchema() {
      return this.configChooser.getSchema(this.schema);
   }

   public FileFormat getFileFormat() {
      return this.getDataConfigs().getFileFormat();
   }

   public String getFileFormatName() {
      return this.fileFormatName;
   }

   public String getStage() {
      return this.stage;
   }

   public String getStageDatabase() {
      return this.stageDatabase.isEmpty() ? this.getDatabase() : this.stageDatabase;
   }

   public String getStageSchema() {
      return this.stageSchema.isEmpty() ? this.getSchema() : this.stageSchema;
   }

   public String getOnErrorStage() {
      return this.onErrorConfigStage.getOnError();
   }

   public String getStageUrl() {
      return this.stageUrl;
   }

   public StageLocation getStageLocation() {
      return this.stageLocation;
   }

   public String getRegionId() {
      return this.stageRegion;
   }

   protected String getStageInformation(Connection connection, String column) {
      String db = SqlSchemaUtils.getEntityName(this.getStageDatabase(), this.dataConfigs.isUpperCaseSchema());
      String schema = SqlSchemaUtils.getEntityName(this.getStageSchema(), this.dataConfigs.isUpperCaseSchema());
      String stage = SqlSchemaUtils.getEntityName(this.getStage(), this.dataConfigs.isUpperCaseSchema());
      String ddlQuery = String.format("select %s from INFORMATION_SCHEMA.STAGES where STAGE_CATALOG = '%s' and STAGE_SCHEMA = '%s' and STAGE_NAME = '%s'", column, db, schema, stage);

      try {
         Statement statement = connection.createStatement();

         String var9;
         label50: {
            try {
               ResultSet resultSet = statement.executeQuery(ddlQuery);
               if (!resultSet.next()) {
                  var9 = null;
                  break label50;
               }

               var9 = resultSet.getString(1);
            } catch (Throwable var11) {
               if (statement != null) {
                  try {
                     statement.close();
                  } catch (Throwable var10) {
                     var11.addSuppressed(var10);
                  }
               }

               throw var11;
            }

            if (statement != null) {
               statement.close();
            }

            return var9;
         }

         if (statement != null) {
            statement.close();
         }

         return var9;
      } catch (SQLException var12) {
         LOG.warn("Error running query '{}': {}", ddlQuery, var12);
         return null;
      }
   }

   public SnowflakeBaseDataConfig getDataConfigs() {
      return this.dataConfigs;
   }

   public List init(Stage.Context context, SnowflakeBaseDataConfig dataConfigs, StageLocation stageLocation, boolean tableAutoCreate, boolean dataDrift) {
      this.context = context;
      this.dataConfigs = dataConfigs;
      this.stageLocation = stageLocation;
      this.configChooser = this.snowflakeConnection.getConnectionConfigurationChooser(this.snowflakeConnectionSelection);
      List issues = new ArrayList();
      if (context.getRunnerId() == 0) {
         SnowflakeConfigContext.Builder snowflakeConfigContextBuilder = SnowflakeConfigContext.builder();
         String configGroup = (String)this.configChooser.valueOrConnectionValue("TABLE_DEFINITION", "DESTINATION");
         String configNameWarehouse = (String)this.configChooser.valueOrConnectionValue("config.snowflake.warehouse", "config.snowflake.snowflakeConnection.warehouse");
         String configNameDatabase = (String)this.configChooser.valueOrConnectionValue("config.snowflake.database", "config.snowflake.snowflakeConnection.database");
         String configNameSchema = (String)this.configChooser.valueOrConnectionValue("config.snowflake.schema", "config.snowflake.snowflakeConnection.schema");
         ErrorCode errorCode;
         if (StringUtils.isBlank(this.getWarehouse())) {
            errorCode = (ErrorCode)this.configChooser.valueOrConnectionValue(Errors.SNOWFLAKE_114, Errors.SNOWFLAKE_117);
            issues.add(context.createConfigIssue(configGroup, configNameWarehouse, errorCode, new Object[0]));
         }

         if (StringUtils.isBlank(this.getDatabase())) {
            errorCode = (ErrorCode)this.configChooser.valueOrConnectionValue(Errors.SNOWFLAKE_115, Errors.SNOWFLAKE_118);
            issues.add(context.createConfigIssue(configGroup, configNameDatabase, errorCode, new Object[0]));
         }

         if (StringUtils.isBlank(this.getSchema())) {
            errorCode = (ErrorCode)this.configChooser.valueOrConnectionValue(Errors.SNOWFLAKE_116, Errors.SNOWFLAKE_119);
            issues.add(context.createConfigIssue(configGroup, configNameSchema, errorCode, new Object[0]));
         }

         String entityName;
         if (issues.isEmpty()) {
            try {
               HikariDataSourceBuilder dataSourceBuilder = new HikariDataSourceBuilder();
               this.dataSource = dataSourceBuilder.setContext(context).setSnowflakeConnection(this.snowflakeConnection).setDatabase(this.getDatabase()).setWarehouse(this.getWarehouse()).setSchemaName(this.getSchema()).setUpperCaseEntityNames(dataConfigs.isUpperCaseSchema()).setConnectionPoolSize(this.connectionPoolSize).build();
               this.dataSourceOperator = (new DataSourceOperator.Builder()).setContext(context).setDataSource(this.dataSource).setQueriesPerSecond(0).setQueryMaxWaitTime(Integer.MAX_VALUE).setQueryMaxRetries(1).setQueryRetryInterval(10).build();
               snowflakeConfigContextBuilder.setDataSourceOperator(this.dataSourceOperator);
            } catch (Exception var22) {
               entityName = ErrorInformationRetriever.retrieveErrorCause(var22);
               LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_11, var22, new Object[]{entityName}));
               issues.add(context.createConfigIssue("DESTINATION", null, Errors.SNOWFLAKE_11, new Object[]{entityName, var22}));
            }
         }

         if (issues.isEmpty()) {
            try {
               Connection conn = this.dataSource.getConnection();

               try {
                  entityName = SqlSchemaUtils.getQuotedEntityName(this.getWarehouse(), dataConfigs.isUpperCaseSchema());
                  ConfigIssue issue = SqlUtils.checkEntity(context, configGroup, configNameWarehouse, conn, "use warehouse " + entityName);
                  if (issue != null) {
                     issues.add(issue);
                  }

                  entityName = SqlSchemaUtils.getQuotedEntityName(this.getDatabase(), dataConfigs.isUpperCaseSchema());
                  issue = SqlUtils.checkEntity(context, configGroup, configNameDatabase, conn, "use database " + entityName);
                  if (issue != null) {
                     issues.add(issue);
                  }

                  entityName = SqlSchemaUtils.getQuotedEntityName(this.getSchema(), dataConfigs.isUpperCaseSchema());
                  issue = SqlUtils.checkEntity(context, configGroup, configNameSchema, conn, "use schema " + entityName);
                  if (issue != null) {
                     issues.add(issue);
                  }

                  entityName = String.format("%s.%s.%s", SqlSchemaUtils.getQuotedEntityName(this.getStageDatabase(), dataConfigs.isUpperCaseSchema()), SqlSchemaUtils.getQuotedEntityName(this.getStageSchema(), dataConfigs.isUpperCaseSchema()), SqlSchemaUtils.getQuotedEntityName(this.getStage(), dataConfigs.isUpperCaseSchema()));
                  issue = SqlUtils.checkEntity(context, "STAGE", "config.snowflake.stage", conn, "describe stage " + entityName);
                  if (issue != null) {
                     issues.add(issue);
                  } else if (stageLocation != StageLocation.INTERNAL) {
                     this.stageUrl = this.getStageInformation(conn, "STAGE_URL");
                     if (this.stageUrl == null) {
                        issues.add(context.createConfigIssue("TABLE_DEFINITION", "config.snowflake.stage", Errors.SNOWFLAKE_46, new Object[0]));
                     }

                     if (stageLocation == StageLocation.AWS_S3) {
                        this.stageRegion = this.getStageInformation(conn, "STAGE_REGION");
                        if (this.stageRegion == null) {
                           issues.add(context.createConfigIssue("TABLE_DEFINITION", "config.snowflake.stage", Errors.SNOWFLAKE_48, new Object[0]));
                        }
                     }
                  }

                  this.fileFormatName = this.getDataConfigs().getFileFormatName();
                  Statement statement;
                  String ddlQuery;
                  if (!this.getFileFormatName().isEmpty()) {
                     entityName = String.format("%s.%s.%s", SqlSchemaUtils.getQuotedEntityName(this.getDatabase(), dataConfigs.isUpperCaseSchema()), SqlSchemaUtils.getQuotedEntityName(this.getSchema(), dataConfigs.isUpperCaseSchema()), SqlSchemaUtils.getQuotedEntityName(this.getFileFormatName(), dataConfigs.isUpperCaseSchema()));

                     try {
                        statement = conn.createStatement();

                        try {
                           if (dataConfigs.isDefaultsFromSnowflake()) {
                              issues.addAll(dataConfigs.setFileFormatDefaultsFromSnowflake(statement, entityName));
                           }
                        } catch (Throwable var25) {
                           if (statement != null) {
                              try {
                                 statement.close();
                              } catch (Throwable var21) {
                                 var25.addSuppressed(var21);
                              }
                           }

                           throw var25;
                        }

                        if (statement != null) {
                           statement.close();
                        }
                     } catch (SQLException var26) {
                        ddlQuery = ErrorInformationRetriever.retrieveErrorCause(var26);
                        LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_75, var26, new Object[]{ddlQuery}));
                        issues.add(context.createConfigIssue("DATA_DEFAULTS", "config.snowflake.fileFormat", Errors.SNOWFLAKE_75, new Object[]{ddlQuery}));
                     }
                  } else {
                     this.fileFormatName = "SDC_TEMP_" + UUID.randomUUID().toString().toUpperCase().replace("-", "");

                     try {
                        statement = conn.createStatement();

                        try {
                           ddlQuery = null;

                           try {
                              entityName = String.format("%s.%s.%s", SqlSchemaUtils.getQuotedEntityName(this.getDatabase(), dataConfigs.isUpperCaseSchema()), SqlSchemaUtils.getQuotedEntityName(this.getSchema(), dataConfigs.isUpperCaseSchema()), SqlSchemaUtils.getQuotedEntityName(this.fileFormatName, dataConfigs.isUpperCaseSchema()));
                              ddlQuery = this.generateFileFormat(entityName);
                           } catch (Exception var20) {
                              issues.add(context.createConfigIssue("DATA", "config.snowflake.fileFormat", Errors.SNOWFLAKE_83, new Object[]{this.getDataConfigs().fileFormat}));
                           }

                           if (issues.isEmpty()) {
                              statement.execute(ddlQuery);
                              this.usingTemporaryFileFormat = true;
                           }
                        } catch (Throwable var23) {
                           if (statement != null) {
                              try {
                                 statement.close();
                              } catch (Throwable var19) {
                                 var23.addSuppressed(var19);
                              }
                           }

                           throw var23;
                        }

                        if (statement != null) {
                           statement.close();
                        }
                     } catch (SQLException var24) {
                        ddlQuery = ErrorInformationRetriever.retrieveErrorCause(var24);
                        LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_47, var24, new Object[]{ddlQuery}));
                        issues.add(context.createConfigIssue("DATA", null, Errors.SNOWFLAKE_47, new Object[]{ddlQuery}));
                     }
                  }
               } catch (Throwable var27) {
                  if (conn != null) {
                     try {
                        conn.close();
                     } catch (Throwable var18) {
                        var27.addSuppressed(var18);
                     }
                  }

                  throw var27;
               }

               if (conn != null) {
                  conn.close();
               }
            } catch (SQLException var28) {
               entityName = ErrorInformationRetriever.retrieveErrorCause(var28);
               LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_17, var28, new Object[]{entityName}));
               issues.add(context.createConfigIssue("TABLE_DEFINITION", null, Errors.SNOWFLAKE_17, new Object[]{entityName}));
            }

            if (issues.isEmpty()) {
               TableDefStore tableDefStore = new CacheTableDefStore(JdbcTableDefStore.builder().setDataSourceOperator(this.dataSourceOperator).setDatabase(this.getDatabase()).setSchema(this.getSchema()).setAutoCreate(tableAutoCreate).setDataDriftEnabled(dataDrift).setUpperCaseSchema(dataConfigs.isUpperCaseSchema()).build());
               snowflakeConfigContextBuilder.setTableDefStore(tableDefStore);
            }
         }

         if (issues.isEmpty()) {
            this.snowflakeConfigContext = snowflakeConfigContextBuilder.build();
            context.getStageRunnerSharedMap().put(SnowflakeConfigContext.class.getName(), this.snowflakeConfigContext);
            context.getStageRunnerSharedMap().put("snowflake.fileFormat", this.fileFormatName);
         }
      } else {
         this.snowflakeConfigContext = (SnowflakeConfigContext)context.getStageRunnerSharedMap().get(SnowflakeConfigContext.class.getName());
         if (this.snowflakeConfigContext == null) {
            issues.add(context.createConfigIssue("DESTINATION", null, Errors.SNOWFLAKE_50, new Object[]{"Snowflake Configuration Context"}));
         } else {
            this.fileFormatName = (String)context.getStageRunnerSharedMap().get("snowflake.fileFormat");
         }
      }

      return issues;
   }

   public String generateFileFormat(String fileFormatName) {
      switch (this.getFileFormat()) {
         case CSV:
            return FileFormatGenerator.generateCsvFileFormat(fileFormatName, this.dataConfigs.getCsvFileFormatConfig(), this.dataConfigs.getSnowflakeFileFormatConfig());
         case JSON:
            return FileFormatGenerator.generateJsonFileFormat(fileFormatName, this.dataConfigs.getJsonFileFormatConfig(), this.dataConfigs.getSnowflakeFileFormatConfig());
         case PARQUET:
            return FileFormatGenerator.generateParquetFileFormat(fileFormatName, this.dataConfigs.getSnowflakeFileFormatConfig());
         default:
            throw new UnsupportedOperationException();
      }
   }

   public void destroy(boolean dropFileFormat) {
      if (this.context != null && this.context.getRunnerId() == 0) {
         if (this.usingTemporaryFileFormat && this.snowflakeConfigContext != null && dropFileFormat) {
            try {
               String entityName = String.format("%s.%s.%s", SqlSchemaUtils.getQuotedEntityName(this.getDatabase(), this.dataConfigs.isUpperCaseSchema()), SqlSchemaUtils.getQuotedEntityName(this.getSchema(), this.dataConfigs.isUpperCaseSchema()), SqlSchemaUtils.getQuotedEntityName(this.fileFormatName, this.dataConfigs.isUpperCaseSchema()));
               String ddlQuery = String.format("drop file format %s", entityName);
               this.snowflakeConfigContext.getDataSourceOperator().query(ddlQuery).execute();
            } catch (SQLException var4) {
               LOG.warn("Could not drop file format '{}': ", this.fileFormatName, var4);
            }
         }

         if (this.snowflakeConfigContext != null && this.snowflakeConfigContext.getDataSourceOperator() != null) {
            this.snowflakeConfigContext.getDataSourceOperator().terminate();
         }

         this.snowflakeConfigContext = null;
         if (this.dataSource != null && !this.dataSource.isClosed()) {
            this.dataSource.close();
         }
      }

   }

   public TableDefStore getTableDefStore() {
      return this.snowflakeConfigContext.getTableDefStore();
   }
}
