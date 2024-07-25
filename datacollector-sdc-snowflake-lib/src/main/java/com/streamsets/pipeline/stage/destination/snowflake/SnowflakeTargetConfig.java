package com.streamsets.pipeline.stage.destination.snowflake;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigIssue;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.connection.snowpipe.SnowpipeConnection;
import com.streamsets.pipeline.lib.connection.snowpipe.SnowpipeProtocol;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorInformationRetriever;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.util.PrivateKeyReader;
import com.streamsets.pipeline.stage.destination.snowflake.definitions.SnowflakeTargetConfigs;
import com.streamsets.pipeline.stage.destination.snowflake.triggers.MergeTrigger;
import com.streamsets.pipeline.stage.destination.snowflake.triggers.PipeTrigger;
import com.streamsets.pipeline.stage.destination.snowflake.triggers.PipeTriggerCache;
import com.streamsets.pipeline.stage.destination.snowflake.triggers.PipeTriggerCacheBuilder;
import com.streamsets.pipeline.stage.destination.snowflake.triggers.SnowflakeCopyIntoGenerator;
import com.streamsets.pipeline.stage.destination.snowflake.triggers.SnowflakeMergeGenerator;
import com.streamsets.pipeline.stage.lib.Errors;
import com.streamsets.pipeline.stage.lib.common.snowflake.SnowflakeBaseConfig;
import com.streamsets.pipeline.stage.lib.common.snowflake.SnowflakeConfigContext;
import com.streamsets.pipeline.stage.lib.common.snowflake.utils.SqlUtils;
import com.streamsets.stage.config.definitions.TargetDataConfigs;
import com.streamsets.stage.config.triggers.CopyIntoTrigger;
import com.streamsets.stage.config.triggers.LoadTrigger;
import com.streamsets.stage.config.triggers.MergeGenerator;
import com.streamsets.stage.config.utils.EntityValidator;
import com.streamsets.stage.config.utils.SqlSchemaUtils;
import com.zaxxer.hikari.HikariDataSource;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.PrivateKey;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import net.snowflake.ingest.SimpleIngestManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SnowflakeTargetConfig extends SnowflakeBaseConfig implements SnowflakeTargetConfigs {
   private static final Logger LOG = LoggerFactory.getLogger(SnowflakeTargetConfig.class);
   private PrivateKey privateKey;
   private boolean isTableElVar;
   private boolean tableAutoCreate;
   private String normalizedTable;
   private SnowflakeTargetDataConfig targetDataConfigs;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.STRING,
      label = "Table",
      displayPosition = 110,
      group = "TABLE_DEFINITION",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public String table;
   @ConfigDefBean(
      groups = {"SNOWPIPE"},
      dependencies = {@Dependency(
   configName = "usePipe",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "pipeAutoCreate",
   triggeredByValues = {"true"}
)}
   )
   public SnowflakeOnErrorConfigSnowpipe onErrorConfigSnowpipe = new SnowflakeOnErrorConfigSnowpipe();
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      defaultValue = "false",
      type = Type.BOOLEAN,
      label = "Use Snowpipe",
      description = "Used only when ingesting new (non CDC) data.",
      displayPosition = 115,
      group = "TABLE_DEFINITION"
   )
   public boolean usePipe;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = false,
      defaultValue = "false",
      type = Type.BOOLEAN,
      label = "Table Auto Create",
      description = "Enables creating new tables as needed",
      displayPosition = 215,
      group = "TABLE_DEFINITION",
      dependencies = {@Dependency(
   configName = "^config.data.dataDriftEnabled",
   triggeredByValues = {"true"}
)}
   )
   public boolean driftTtableAutoCreate;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      defaultValue = "false",
      type = Type.BOOLEAN,
      label = "Table Auto Create",
      description = "Enables creating new tables as needed",
      displayPosition = 215,
      group = "TABLE_DEFINITION",
      dependencies = {@Dependency(
   configName = "usePipe",
   triggeredByValues = {"true"}
)}
   )
   public boolean snowpipeTableAutoCreate;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = false,
      defaultValue = "false",
      type = Type.BOOLEAN,
      label = "Snowpipe Auto Create",
      description = "Enables creating new Snowpipes as needed",
      displayPosition = 220,
      group = "TABLE_DEFINITION",
      dependencies = {@Dependency(
   configName = "usePipe",
   triggeredByValues = {"true"}
)}
   )
   public boolean pipeAutoCreate;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.STRING,
      label = "Pipe",
      description = "Used only when ingesting new (non CDC) data",
      displayPosition = 10,
      group = "SNOWPIPE",
      dependencies = {@Dependency(
   configName = "snowpipeTableAutoCreate",
   triggeredByValues = {"false"}
), @Dependency(
   configName = "pipeAutoCreate",
   triggeredByValues = {"false"}
)}
   )
   public String pipe;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.STRING,
      label = "Pipe Prefix",
      description = "Used only when ingesting new (non CDC) data. Pipe name is prefixed by this parameter and suffixed by the table name",
      displayPosition = 10,
      group = "SNOWPIPE",
      defaultValue = "${pipeline:id()}",
      dependencies = {@Dependency(
   configName = "pipeAutoCreate",
   triggeredByValues = {"true"}
)}
   )
   public String pipePrefix;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.NUMBER,
      label = "Number of Snowpipe Connections to Cache",
      description = "A cache miss will cause an attempt to create a pipe",
      displayPosition = 20,
      defaultValue = "500",
      min = 1L,
      group = "SNOWPIPE",
      dependencies = {@Dependency(
   configName = "pipeAutoCreate",
   triggeredByValues = {"true"}
)}
   )
   public int pipeCacheSize;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      type = Type.MODEL,
      connectionType = "STREAMSETS_SNOWPIPE",
      defaultValue = "MANUAL",
      label = "Snowpipe Connection",
      group = "SNOWPIPE",
      displayPosition = -500,
      dependencies = {@Dependency(
   configName = "usePipe",
   triggeredByValues = {"true"}
)}
   )
   @ValueChooserModel(ConnectionDef.Constants.ConnectionChooserValues.class)
   public String snowpipeConnectionSelection = "MANUAL";
   @ConfigDefBean(
      groups = {"SNOWPIPE"},
      dependencies = {@Dependency(
   configName = "snowpipeConnectionSelection",
   triggeredByValues = {"MANUAL"}
)}
   )
   public SnowpipeConnection snowpipeConnection;

   public boolean isUsePipe() {
      return !this.targetDataConfigs.isCdcData() && this.usePipe;
   }

   public boolean isPipeAutoCreate() {
      return this.isUsePipe() && this.pipeAutoCreate;
   }

   public boolean isTableElVar() {
      return this.isTableElVar;
   }

   private String getNormalizedTable() {
      if (this.isTableElVar()) {
         return this.table;
      } else {
         String tableToRet = this.table;
         tableToRet = tableToRet.startsWith("\"") ? tableToRet.substring(1) : tableToRet;
         tableToRet = tableToRet.endsWith("\"") ? tableToRet.substring(0, tableToRet.length() - 1) : tableToRet;
         return tableToRet;
      }
   }

   public String getTableName() {
      return this.normalizedTable;
   }

   public boolean isTableAutoCreate() {
      return this.tableAutoCreate;
   }

   public boolean isDataDriftEnabled() {
      return !this.usePipe && this.targetDataConfigs.isDataDriftEnabled();
   }

   public String getPipe() {
      return this.pipe;
   }

   public String getOnErrorSnowpipe() {
      return this.onErrorConfigSnowpipe.getOnError();
   }

   String getIngestionUrl() throws StageException {
      String scheme = "https";
      String host = this.snowflakeConnection.getUrlBuilder().getComputingUrl();
      int port = 443;
      if (this.snowpipeConnection.useCustomSnowflakeEndpoint) {
         scheme = this.snowpipeConnection.useTls ? SnowpipeProtocol.HTTPS.getLabel() : SnowpipeProtocol.HTTP.getLabel();
         host = this.snowpipeConnection.customSnowflakeHost;
         port = this.snowpipeConnection.customSnowflakePort;
      }

      return scheme + "://" + host + ":" + port + "/console";
   }

   public List init(Target.Context context, SnowflakeTargetDataConfig dataConfigs, StageLocation stageLocation) {
      this.targetDataConfigs = dataConfigs;
      this.tableAutoCreate = this.isDataDriftEnabled() && this.driftTtableAutoCreate || this.usePipe && this.snowpipeTableAutoCreate;
      List issues = super.init(context, dataConfigs, stageLocation, this.isTableAutoCreate(), this.isDataDriftEnabled());
      String entityName;
      if (dataConfigs.isCdcData()) {
         if (context.getExecutionMode() != ExecutionMode.STANDALONE) {
            issues.add(context.createConfigIssue("DATA", "config.data.cdcData", Errors.SNOWFLAKE_25, new Object[0]));
         }

         if (this.connectionPoolSize > 1) {
            issues.add(context.createConfigIssue("DESTINATION", "config.snowflake.connectionPoolSize", Errors.SNOWFLAKE_26, new Object[0]));
         }
      } else if (this.isUsePipe()) {
         try {
            this.privateKey = PrivateKeyReader.get(this.snowpipeConnection.privateKeyPem.get(), this.snowpipeConnection.privateKeyPassword.get());
         } catch (Exception var14) {
            entityName = ErrorInformationRetriever.retrieveErrorCause(var14);
            LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_45, var14, new Object[]{entityName}));
            issues.add(context.createConfigIssue("SNOWPIPE", "config.snowflake.snowpipeConnection.privateKeyPem", Errors.SNOWFLAKE_45, new Object[]{entityName}));
         }

         if (this.stage.equalsIgnoreCase("~")) {
            issues.add(context.createConfigIssue("STAGE", "config.snowflake.stage", Errors.SNOWFLAKE_76, new Object[0]));
         }
      } else if (dataConfigs.isDataDriftEnabled() && this.usePipe) {
         LOG.info("Snowpipe is not compatible with DataDrift. DataDrift will not be used.");
      }

      if (context.getRunnerId() == 0) {
         this.isTableElVar = EntityValidator.validateElVar(this.table);
         context.getStageRunnerSharedMap().put("snowflake.isTableElVar", this.isTableElVar);
         this.normalizedTable = this.getNormalizedTable();
         context.getStageRunnerSharedMap().put("snowflake.normalizedTable", this.normalizedTable);
         if (issues.isEmpty()) {
            issues.addAll(dataConfigs.getPKInformation(context, this.dataSource));
         }

         if (issues.isEmpty()) {
            try {
               Connection conn = this.dataSource.getConnection();

               try {
                  ConfigIssue issue;
                  if (!this.isTableElVar()) {
                     entityName = String.format("%s.%s.%s", SqlSchemaUtils.getQuotedEntityName(this.getDatabase(), dataConfigs.isUpperCaseSchema()), SqlSchemaUtils.getQuotedEntityName(this.getSchema(), dataConfigs.isUpperCaseSchema()), SqlSchemaUtils.getQuotedEntityName(this.getTableName(), dataConfigs.isUpperCaseSchema()));
                     issue = SqlUtils.checkEntity(context, "TABLE_DEFINITION", "config.snowflake.table", conn, "describe table " + entityName);
                     if (issue != null) {
                        this.tableExists = false;
                        if (!this.isTableAutoCreate()) {
                           issues.add(issue);
                        }
                     } else {
                        this.tableExists = true;
                     }
                  }

                  if (!this.isTableElVar() && this.tableExists) {
                     this.driftTtableAutoCreate = false;
                     this.snowpipeTableAutoCreate = false;
                  }

                  if (!this.isUsePipe()) {
                     entityName = SqlSchemaUtils.getQuotedEntityName(this.getWarehouse(), dataConfigs.isUpperCaseSchema());
                     issue = SqlUtils.checkEntity(context, "TABLE_DEFINITION", "config.snowflake.warehouse", conn, "describe warehouse " + entityName);
                     if (issue != null) {
                        issues.add(issue);
                     }
                  } else if (this.isUsePipe() && !this.pipeAutoCreate) {
                     if (this.isTableAutoCreate()) {
                        issues.add(context.createConfigIssue("TABLE_DEFINITION", "config.snowflake.tableAutoCreate", Errors.SNOWFLAKE_70, new Object[0]));
                     } else {
                        entityName = String.format("%s.%s.%s", SqlSchemaUtils.getQuotedEntityName(this.getDatabase(), dataConfigs.isUpperCaseSchema()), SqlSchemaUtils.getQuotedEntityName(this.getSchema(), dataConfigs.isUpperCaseSchema()), SqlSchemaUtils.getQuotedEntityName(this.getPipe(), dataConfigs.isUpperCaseSchema()));
                        issue = SqlUtils.checkEntity(context, "SNOWPIPE", "config.snowflake.pipe", conn, "describe pipe " + entityName);
                        if (issue != null) {
                           issues.add(issue);
                        }
                     }
                  }
               } catch (Throwable var18) {
                  if (conn != null) {
                     try {
                        conn.close();
                     } catch (Throwable var13) {
                        var18.addSuppressed(var13);
                     }
                  }

                  throw var18;
               }

               if (conn != null) {
                  conn.close();
               }
            } catch (SQLException var19) {
               entityName = ErrorInformationRetriever.retrieveErrorCause(var19);
               LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_17, var19, new Object[]{entityName}));
               issues.add(context.createConfigIssue("TABLE_DEFINITION", null, Errors.SNOWFLAKE_17, new Object[]{entityName}));
            }

            if (this.isUsePipe() && issues.isEmpty()) {
               String fqPipe = String.format("%s.%s.%s", SqlSchemaUtils.getQuotedEntityName(this.getDatabase(), dataConfigs.isUpperCaseSchema()), SqlSchemaUtils.getQuotedEntityName(this.getSchema(), dataConfigs.isUpperCaseSchema()), SqlSchemaUtils.getQuotedEntityName(this.getPipe(), dataConfigs.isUpperCaseSchema()));

               try {
                  entityName = this.getIngestionUrl();

                  try {
                     URL url = new URL(entityName);
                     HttpURLConnection connection = (HttpURLConnection)url.openConnection();
                     connection.setConnectTimeout(10000);
                     connection.setReadTimeout(10000);
                     connection.connect();
                     int responseCode = connection.getResponseCode();
                     switch (responseCode) {
                        case 200:
                        case 301:
                           try {
                              if (!this.pipeAutoCreate) {
                                 SimpleIngestManager manager = new SimpleIngestManager(this.snowflakeConnection.getUrlBuilder().buildAccountIdentifier(), this.snowflakeConnection.user.get(), fqPipe, this.privateKey, url.getProtocol(), url.getHost(), url.getPort());
                                 this.pipeTrigger = new PipeTrigger(manager);
                              } else {
                                 this.pipeTrigger = this.createPipeTriggerCache(this.snowflakeConnection.getUrlBuilder().buildAccountIdentifier(), this.snowflakeConnection.user.get(), this.dataSource, url);
                              }

                              context.getStageRunnerSharedMap().put("snowflake.pipeTrigger", this.pipeTrigger);
                           } catch (Exception var15) {
                              String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var15);
                              LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_12, var15, new Object[]{errorInformation}));
                              if (this.snowpipeConnection.useCustomSnowflakeEndpoint) {
                                 issues.add(context.createConfigIssue("SNOWPIPE", null, Errors.SNOWFLAKE_12, new Object[]{errorInformation}));
                                 break;
                              }

                              issues.add(context.createConfigIssue("DATA_DEFAULTS", null, Errors.SNOWFLAKE_12, new Object[]{errorInformation}));
                           }
                           break;
                        default:
                           String httpInfo = "HTTP STATUS " + responseCode;
                           LOG.error(ErrorLogFormatter.formatError(Errors.SNOWFLAKE_18, new Object[]{entityName, httpInfo}));
                           issues.add(context.createConfigIssue("TABLE_DEFINITION", null, Errors.SNOWFLAKE_18, new Object[]{entityName, httpInfo}));
                     }
                  } catch (Exception var16) {
                     String errorInformation = ErrorInformationRetriever.retrieveErrorCause(var16);
                     LOG.error(ErrorLogFormatter.formatException(Errors.SNOWFLAKE_18, var16, new Object[]{Errors.SNOWFLAKE_18, entityName, errorInformation}));
                     if (this.snowpipeConnection.useCustomSnowflakeEndpoint) {
                        issues.add(context.createConfigIssue("SNOWPIPE", null, Errors.SNOWFLAKE_18, new Object[]{entityName, errorInformation}));
                     } else {
                        issues.add(context.createConfigIssue("DATA_DEFAULTS", null, Errors.SNOWFLAKE_18, new Object[]{entityName, errorInformation}));
                     }
                  }
               } catch (StageException var17) {
                  if (this.snowpipeConnection.useCustomSnowflakeEndpoint) {
                     issues.add(context.createConfigIssue("SNOWPIPE", null, var17.getErrorCode(), var17.getParams()));
                  } else {
                     issues.add(context.createConfigIssue("DATA_DEFAULTS", null, var17.getErrorCode(), var17.getParams()));
                  }
               }
            }
         }

         if (issues.isEmpty() && !this.isTableAutoCreate() && !this.isTableElVar()) {
            try {
               this.snowflakeConfigContext.getTableDefStore().get(this.getTableName());
            } catch (StageException var12) {
               issues.add(context.createConfigIssue("TABLE_DEFINITION", null, var12.getErrorCode(), var12.getParams()));
            }
         }

         if (issues.isEmpty()) {
            context.getStageRunnerSharedMap().put("snowflake.tableAutoCreate", this.tableAutoCreate);
         }
      } else {
         this.snowflakeConfigContext = (SnowflakeConfigContext)context.getStageRunnerSharedMap().get(SnowflakeConfigContext.class.getName());
         if (this.snowflakeConfigContext == null) {
            issues.add(context.createConfigIssue("DATA_DEFAULTS", null, Errors.SNOWFLAKE_50, new Object[]{"Snowflake Configuration Context"}));
         } else {
            this.tableAutoCreate = (Boolean)context.getStageRunnerSharedMap().get("snowflake.tableAutoCreate");
            this.isTableElVar = (Boolean)context.getStageRunnerSharedMap().get("snowflake.isTableElVar");
            this.normalizedTable = (String)context.getStageRunnerSharedMap().get("snowflake.normalizedTable");
         }
      }

      return issues;
   }

   private PipeTriggerCache createPipeTriggerCache(String accountIdentifier, String user, HikariDataSource dataSource, URL url) {
      return (new PipeTriggerCacheBuilder()).setAccountIdentifier(accountIdentifier).setUser(user).setRole(this.snowflakeConnection.getRoleName()).setDatabase(this.getDatabase()).setSchemaName(this.getSchema()).setStageDatabase(this.getStageDatabase()).setStageSchema(this.getStageSchema()).setDataSource(dataSource).setPipePrefix(this.pipePrefix).setPrivateKey(this.privateKey).setIsUpperCase(this.getDataConfigs().isUpperCaseSchema()).setUrl(url).setStage(this.stage).setCacheSize(this.pipeCacheSize).setFileFormat(this.fileFormatName).setOnErrorConfig(this.getOnErrorSnowpipe()).build();
   }

   protected LoadTrigger getPipeTrigger() {
      return (LoadTrigger)this.context.getStageRunnerSharedMap().get("snowflake.pipeTrigger");
   }

   protected MergeTrigger getMergeTrigger(TargetDataConfigs dataConfigs, StageLocation stageLocation) {
      MergeGenerator mergeGenerator = SnowflakeMergeGenerator.builder().setSnowflakeConfigs(this).setStageLocation(stageLocation).setTablesKeyColumns(dataConfigs.getCdcKeyColumnsAllTables()).build();
      return new MergeTrigger(this.snowflakeConfigContext.getDataSourceOperator(), mergeGenerator);
   }

   protected CopyIntoTrigger getCopyIntoTrigger() {
      SnowflakeCopyIntoGenerator generator = SnowflakeCopyIntoGenerator.builder().setSnowflakeConfigs(this).setDataConfigs(this.dataConfigs).build();
      CopyIntoTrigger.QueryExecutor queryExecutor = (copyIntoSQL) -> {
         return this.snowflakeConfigContext.getDataSourceOperator().query(copyIntoSQL).executeQuery();
      };
      return new CopyIntoTrigger(queryExecutor, generator, "rows_loaded");
   }

   public LoadTrigger getLoadTrigger(TargetDataConfigs dataConfigs, StageLocation stageLocation) {
      if (dataConfigs.isCdcData()) {
         return this.getMergeTrigger(dataConfigs, stageLocation);
      } else {
         return (LoadTrigger)(this.isUsePipe() ? this.getPipeTrigger() : this.getCopyIntoTrigger());
      }
   }
}
