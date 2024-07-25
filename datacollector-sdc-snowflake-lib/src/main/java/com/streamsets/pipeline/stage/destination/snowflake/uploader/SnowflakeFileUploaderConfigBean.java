package com.streamsets.pipeline.stage.destination.snowflake.uploader;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigIssue;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.connection.snowflake.SnowflakeConnection;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.destination.snowflake.DataFormat;
import com.streamsets.pipeline.stage.lib.Errors;
import com.streamsets.pipeline.stage.lib.HikariDataSourceBuilder;
import com.streamsets.pipeline.stage.lib.SnowflakeDataSource;
import com.streamsets.pipeline.stage.lib.common.snowflake.fileformat.FileFormatGenerator;
import com.streamsets.pipeline.stage.lib.common.snowflake.fileformat.SnowflakeFileFormatConfig;
import com.streamsets.pipeline.stage.lib.common.snowflake.utils.SqlUtils;
import com.streamsets.stage.config.data.fileformat.CsvFileFormatConfig;
import com.streamsets.stage.config.data.fileformat.JsonFileFormatConfig;
import com.streamsets.stage.config.data.fileformat.XmlFileFormatConfig;
import com.streamsets.stage.config.utils.EntityValidator;
import com.streamsets.stage.config.utils.SqlSchemaUtils;
import com.zaxxer.hikari.HikariDataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SnowflakeFileUploaderConfigBean {
   private static final Logger LOG = LoggerFactory.getLogger(SnowflakeFileUploaderConfigBean.class);
   private LoadingCache fqStageNames = null;
   private final Set createdOrValidatedStages = new HashSet();
   private boolean isEL = false;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_SNOWFLAKE",
      defaultValue = "MANUAL",
      label = "Connection",
      group = "#0",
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
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      label = "Connection Pool Size",
      description = "For reads, specify the number of threads to use for processing. For writes, specify the number of threads for the write, or use 0 to match the number of threads used by the pipeline.",
      type = Type.NUMBER,
      defaultValue = "1",
      min = 1L,
      max = 100L,
      displayPosition = 120,
      group = "DESTINATION"
   )
   public int connectionPoolSize = 1;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      label = "Stage Database",
      description = "Name of the database where the stage is located. When empty, the database defined on the connection tab is used.",
      type = Type.STRING,
      defaultValue = "",
      displayPosition = 10,
      group = "STAGE"
   )
   public String dbName;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      label = "Stage Schema",
      description = "Name of the schema where the stage is located. When empty, the schema defined on the connection is used",
      type = Type.STRING,
      defaultValue = "",
      displayPosition = 20,
      group = "STAGE"
   )
   public String schemaName;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      label = "Stage",
      description = "Snowflake stage to upload files to",
      type = Type.STRING,
      defaultValue = "",
      displayPosition = 30,
      group = "STAGE",
      elDefs = {RecordEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String stageName;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      label = "Upper Case Entity Names",
      description = "Changes all entity names to all caps, including schema, table, column, and file format names",
      type = Type.BOOLEAN,
      defaultValue = "false",
      displayPosition = 35,
      group = "STAGE"
   )
   public boolean upperCaseEntityNames;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      label = "Auto-Create Stage",
      type = Type.BOOLEAN,
      defaultValue = "false",
      displayPosition = 40,
      group = "STAGE"
   )
   public boolean autoCreateStage;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      label = "Data Format",
      type = Type.MODEL,
      defaultValue = "CSV",
      displayPosition = 50,
      group = "STAGE",
      dependsOn = "autoCreateStage",
      triggeredByValue = {"true"}
   )
   @ValueChooserModel(SnowflakeUploaderDataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      label = "File Format Database",
      description = "If not specified, stage database is used",
      type = Type.STRING,
      defaultValue = "",
      dependsOn = "dataFormat",
      triggeredByValue = {"EXISTING"},
      displayPosition = 60,
      group = "STAGE"
   )
   public String fileFormatDB;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      label = "File Format Schema",
      description = "If not specified, stage schema is used",
      type = Type.STRING,
      defaultValue = "",
      dependsOn = "dataFormat",
      triggeredByValue = {"EXISTING"},
      displayPosition = 60,
      group = "STAGE"
   )
   public String fileFormatSchema;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      label = "File Format Name",
      description = "Must exist on Snowflake",
      type = Type.STRING,
      defaultValue = "",
      dependsOn = "dataFormat",
      triggeredByValue = {"EXISTING"},
      displayPosition = 60,
      group = "STAGE"
   )
   public String fileFormatName;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      label = "Upload Threads",
      description = "Specifies the number of threads to use for uploading files",
      type = Type.NUMBER,
      defaultValue = "1",
      min = 0L,
      displayPosition = 70,
      group = "STAGE"
   )
   public int parallelism;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      label = "Auto-compress Uploaded Files",
      type = Type.BOOLEAN,
      defaultValue = "false",
      displayPosition = 80,
      group = "STAGE"
   )
   public boolean autoCompress;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      label = "Temporary Directory Path",
      description = "If not specified, default temp directory is used. Not used if incoming file is reading from a local directory",
      type = Type.STRING,
      defaultValue = "",
      displayPosition = 90,
      group = "STAGE"
   )
   public String tempDirPath;
   private String fqFormatName;
   private String fqStageName;
   @ConfigDefBean(
      groups = {"FILE_FORMAT"},
      dependencies = {@Dependency(
   configName = "autoCreateStage",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "dataFormat",
   triggeredByValues = {"CSV"}
)}
   )
   public CsvFileFormatConfig csv;
   @ConfigDefBean(
      groups = {"FILE_FORMAT"},
      dependencies = {@Dependency(
   configName = "autoCreateStage",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "dataFormat",
   triggeredByValues = {"JSON"}
)}
   )
   public JsonFileFormatConfig json;
   @ConfigDefBean(
      groups = {"FILE_FORMAT"},
      dependencies = {@Dependency(
   configName = "autoCreateStage",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "dataFormat",
   triggeredByValues = {"XML"}
)}
   )
   public XmlFileFormatConfig xml;
   @ConfigDefBean(
      groups = {"FILE_FORMAT"},
      dependencies = {@Dependency(
   configName = "autoCreateStage",
   triggeredByValues = {"true"}
)}
   )
   public SnowflakeFileFormatConfig snowflakeFileFormatConfig;
   private SnowflakeDataSource dataSource;
   @VisibleForTesting
   protected Connection connection;
   private static final String DROP_FILE_FORMAT_TEMPLATE = "DROP FILE FORMAT IF EXISTS %s;";
   static final String CREATE_STAGE_TEMPLATE = "CREATE STAGE IF NOT EXISTS %s FILE_FORMAT = (FORMAT_NAME = '%s') COMMENT = 'Created By StreamSets Pipeline ID %s';";

   public String getFqFormatName() {
      return this.fqFormatName;
   }

   public String getStageDatabase() {
      return StringUtils.isEmpty(this.dbName) ? this.snowflakeConnection.database : this.dbName;
   }

   public String getStageSchema() {
      return StringUtils.isEmpty(this.schemaName) ? this.snowflakeConnection.schema : this.schemaName;
   }

   public synchronized String getFqStageName(String stage) {
      if (this.isEL()) {
         return (String)this.fqStageNames.getUnchecked(stage);
      } else {
         if (StringUtils.isBlank(this.fqStageName)) {
            this.fqStageName = this.generateFqStageName(stage);
         }

         return this.fqStageName;
      }
   }

   @VisibleForTesting
   HikariDataSourceBuilder getHikariDataSourceBuilder() {
      return new HikariDataSourceBuilder();
   }

   public List init(Target.Context context) {
      List issues = new ArrayList();
      this.csv.trimSpaces = this.snowflakeFileFormatConfig.isTrimSpaces();
      if (this.stageName.contains("%")) {
         issues.add(context.createConfigIssue("STAGE", "config.stageName", Errors.SNOWFLAKE_66, new Object[0]));
      }

      if (issues.isEmpty()) {
         HikariDataSourceBuilder dataSourceBuilder = this.getHikariDataSourceBuilder();

         try {
            LOG.debug("Creating data source to connect to Snowflake");
            this.dataSource = dataSourceBuilder.setContext(context).setSnowflakeConnection(this.snowflakeConnection).setDatabase(this.getStageDatabase()).setSchemaName(this.getStageSchema()).setUpperCaseEntityNames(this.upperCaseEntityNames).setConnectionPoolSize(this.connectionPoolSize).build();
         } catch (Exception var7) {
            String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var7);
            LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_11, var7, new Object[]{errorInformation}));
            issues.add(context.createConfigIssue("DESTINATION", null, Errors.SNOWFLAKE_11, new Object[]{errorInformation}));
         }
      }

      if (issues.isEmpty()) {
         try {
            if (LOG.isDebugEnabled()) {
               LOG.debug("Creating Connection to connect to Snowflake");
            }

            this.connection = this.dataSource.getConnection();
            issues.addAll(this.initDatabaseAndSchema(this.connection, context));
         } catch (Exception var6) {
            String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var6);
            LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_17, var6, new Object[]{errorInformation}));
            issues.add(context.createConfigIssue("DESTINATION", null, Errors.SNOWFLAKE_17, new Object[]{errorInformation}));
         }
      }

      if (issues.isEmpty()) {
         this.fqStageNames = CacheBuilder.newBuilder().maximumSize(50L).build(new CacheLoader() {
            public String load(String s) throws Exception {
               return SnowflakeFileUploaderConfigBean.this.generateFqStageName(s);
            }
         });
         if (this.autoCreateStage) {
            this.updateFileFormatNameIfNeeded();
            this.fqFormatName = this.generateFQFormatName();
            if (LOG.isDebugEnabled()) {
               LOG.debug("File Format Name being used: {}", this.fqFormatName);
            }

            this.createOrValidateFileFormat(issues, context);
         }

         this.isEL = EntityValidator.validateElVar(this.stageName);
         if (this.isEL() && !this.autoCreateStage) {
            issues.add(context.createConfigIssue("STAGE", "config.autoCreateStage", Errors.SNOWFLAKE_74, new Object[0]));
            return issues;
         }

         if (issues.isEmpty() && !this.isEL()) {
            if (LOG.isDebugEnabled()) {
               LOG.debug("Stage Name being used: {}", this.fqStageName);
            }

            this.createOrValidateStage(issues, context, this.stageName);
         }
      }

      return issues;
   }

   private List initDatabaseAndSchema(Connection conn, Target.Context context) {
      List issues = new ArrayList();
      String entityName;
      ConfigIssue issue;
      if (StringUtils.isBlank(this.getStageDatabase())) {
         issues.add(context.createConfigIssue("STAGE", "config.dbName", Errors.SNOWFLAKE_115, new Object[0]));
      } else {
         entityName = SqlSchemaUtils.getQuotedEntityName(this.getStageDatabase(), this.upperCaseEntityNames);
         issue = SqlUtils.checkEntity(context, "STAGE", "config.dbName", conn, "use database " + entityName);
         if (issue != null) {
            issues.add(issue);
         }
      }

      if (StringUtils.isBlank(this.getStageSchema())) {
         issues.add(context.createConfigIssue("STAGE", "config.schemaName", Errors.SNOWFLAKE_116, new Object[0]));
      } else {
         entityName = SqlSchemaUtils.getQuotedEntityName(this.getStageSchema(), this.upperCaseEntityNames);
         issue = SqlUtils.checkEntity(context, "STAGE", "config.schemaName", conn, "use schema " + entityName);
         if (issue != null) {
            issues.add(issue);
         }
      }

      return issues;
   }

   @VisibleForTesting
   private @NotNull String generateFqStageName(String stage) {
      return SqlSchemaUtils.getQuotedEntityName(this.getStageDatabase(), this.upperCaseEntityNames) + "." + SqlSchemaUtils.getQuotedEntityName(this.getStageSchema(), this.upperCaseEntityNames) + "." + SqlSchemaUtils.getQuotedEntityName(stage, this.upperCaseEntityNames);
   }

   @VisibleForTesting
   String generateFQFormatName() {
      this.updateFileFormatNameIfNeeded();
      if (StringUtils.isBlank(this.fileFormatDB)) {
         this.fileFormatDB = this.getStageDatabase();
      }

      if (StringUtils.isBlank(this.fileFormatSchema)) {
         this.fileFormatSchema = this.getStageSchema();
      }

      this.fqFormatName = SqlSchemaUtils.getQuotedEntityName(this.fileFormatDB, this.upperCaseEntityNames) + "." + SqlSchemaUtils.getQuotedEntityName(this.fileFormatSchema, this.upperCaseEntityNames) + "." + SqlSchemaUtils.getQuotedEntityName(this.fileFormatName, this.upperCaseEntityNames);
      return this.fqFormatName;
   }

   @VisibleForTesting
   private void updateFileFormatNameIfNeeded() {
      this.fileFormatName = this.dataFormat == DataFormat.EXISTING ? this.fileFormatName : "SDC_TEMP_" + UUID.randomUUID().toString().toUpperCase().replace("-", "");
   }

   public HikariDataSource getDataSource() {
      return this.dataSource;
   }

   public Connection getConnection() {
      return this.connection;
   }

   public void destroy() {
      try {
         if (this.connection != null) {
            this.connection.close();
         }
      } catch (Exception var2) {
         LOG.error("Error while attempting to close connection to Snowflake", ErrorInformationRetriever.retrieveErrorCause(var2));
      }

      if (this.dataSource != null) {
         this.dataSource.close();
      }

   }

   @VisibleForTesting
   void createOrValidateStage(List issues, Target.Context context, String stageName) {
      String stage = this.getFqStageName(stageName);
      if (!this.autoCreateStage) {
         ConfigIssue issue = SqlUtils.checkEntity(context, "STAGE", "config.stageName", this.connection, "describe stage " + stage);
         if (issue != null) {
            issues.add(issue);
         } else {
            this.createdOrValidatedStages.add(stage);
         }

      } else {
         if (!this.isEL()) {
            try {
               this.createStage(context, stageName);
               this.createdOrValidatedStages.add(stage);
            } catch (Exception var7) {
               String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var7);
               LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_72, var7, new Object[]{stage, errorInformation}));
               issues.add(context.createConfigIssue("STAGE", "config.stageName", Errors.SNOWFLAKE_72, new Object[]{stage, errorInformation}));
            }
         }

      }
   }

   void createStage(Target.Context context, String stageName) throws SQLException {
      String stage = this.getFqStageName(stageName);
      if (this.createdOrValidatedStages.contains(stage)) {
         LOG.info("Stage {} was previously created or validated by Data Collector. Will not attempt to create it", stage);
      } else {
         String createStage = String.format("CREATE STAGE IF NOT EXISTS %s FILE_FORMAT = (FORMAT_NAME = '%s') COMMENT = 'Created By StreamSets Pipeline ID %s';", stage, this.fqFormatName, context.getPipelineId());
         if (LOG.isDebugEnabled()) {
            LOG.info("Attempting to create stage: {}", stage);
         }

         try {
            Statement s = this.connection.createStatement();

            try {
               s.execute(createStage);
            } catch (Throwable var9) {
               if (s != null) {
                  try {
                     s.close();
                  } catch (Throwable var8) {
                     var9.addSuppressed(var8);
                  }
               }

               throw var9;
            }

            if (s != null) {
               s.close();
            }

         } catch (SQLException var10) {
            LOG.error("Error while attempting to create stage");
            throw var10;
         }
      }
   }

   @VisibleForTesting
   void createOrValidateFileFormat(List issues, Target.Context context) {
      if (this.autoCreateStage) {
         String fileFormatQuery = "";
         switch (this.dataFormat) {
            case CSV:
               fileFormatQuery = FileFormatGenerator.generateCsvFileFormat(this.fqFormatName, this.csv, this.snowflakeFileFormatConfig);
               break;
            case JSON:
               fileFormatQuery = FileFormatGenerator.generateJsonFileFormat(this.fqFormatName, this.json, this.snowflakeFileFormatConfig);
               break;
            case AVRO:
               fileFormatQuery = FileFormatGenerator.generateAvroFileFormat(this.fqFormatName, this.snowflakeFileFormatConfig);
               break;
            case ORC:
               fileFormatQuery = FileFormatGenerator.generateOrcFileFormat(this.fqFormatName, this.snowflakeFileFormatConfig);
               break;
            case PARQUET:
               fileFormatQuery = FileFormatGenerator.generateParquetFileFormat(this.fqFormatName, this.snowflakeFileFormatConfig);
               break;
            case XML:
               fileFormatQuery = FileFormatGenerator.generateXmlFileFormat(this.fqFormatName, this.xml);
               break;
            case EXISTING:
               ConfigIssue issue = SqlUtils.checkEntity(context, "STAGE", "config.fileFormatName", this.connection, "describe file format " + this.fqFormatName);
               if (issue != null) {
                  issues.add(issue);
               }

               return;
            default:
               throw new RuntimeException("Should not reach here");
         }

         try {
            Statement s = this.connection.createStatement();

            try {
               s.execute(fileFormatQuery);
            } catch (Throwable var8) {
               if (s != null) {
                  try {
                     s.close();
                  } catch (Throwable var7) {
                     var8.addSuppressed(var7);
                  }
               }

               throw var8;
            }

            if (s != null) {
               s.close();
            }
         } catch (Exception var9) {
            String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var9);
            LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_71, var9, new Object[]{this.fqFormatName, errorInformation}));
            issues.add(context.createConfigIssue("STAGE", "config.fileFormatName", Errors.SNOWFLAKE_71, new Object[]{this.fqFormatName, errorInformation}));
         }

      }
   }

   public boolean isEL() {
      return this.isEL;
   }
}
