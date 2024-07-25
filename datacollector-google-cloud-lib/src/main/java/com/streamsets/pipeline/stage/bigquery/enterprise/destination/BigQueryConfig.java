package com.streamsets.pipeline.stage.bigquery.enterprise.destination;

import com.google.cloud.bigquery.BigQuery;
import com.google.cloud.bigquery.Dataset;
import com.google.cloud.bigquery.Table;
import com.google.common.annotations.VisibleForTesting;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.googlecloud.BigQueryCredentialsConfig;
import com.streamsets.pipeline.stage.bigquery.enterprise.configuration.BigQueryProxyConfig;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions.BigQueryTableDefStore;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.triggers.BatchLoadTrigger;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.triggers.BigQueryMergeGenerator;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.triggers.MergeTrigger;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.utils.BigQueryApiHelper;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.utils.BigQueryTablePartition;
import com.streamsets.pipeline.stage.bigquery.enterprise.lib.BigQueryStagesCommon;
import com.streamsets.stage.config.data.fileformat.FileFormat;
import com.streamsets.stage.config.definitions.BaseDataLoadingConfig;
import com.streamsets.stage.config.definitions.CacheTableDefStore;
import com.streamsets.stage.config.definitions.DataLoadingDestinationConfigs;
import com.streamsets.stage.config.definitions.StageConfigs;
import com.streamsets.stage.config.definitions.TableDefStore;
import com.streamsets.stage.config.definitions.TargetDataConfigs;
import com.streamsets.stage.config.triggers.LoadTrigger;
import com.streamsets.stage.config.triggers.MergeGenerator;
import com.streamsets.stage.config.utils.DestinationAvroSchemaSource;
import com.streamsets.stage.config.utils.EntityValidator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BigQueryConfig extends BaseDataLoadingConfig implements DataLoadingDestinationConfigs {
   private static final Logger LOG = LoggerFactory.getLogger(BigQueryConfig.class);
   private static final String CDC_DATA_CONFIG = "config.data.cdcData";
   private final Map partitionConfigurationMap = new HashMap();
   private BigQueryApiHelper bigQueryApiHelper;
   @ConfigDefBean
   public BigQueryCredentialsConfig credentials = new BigQueryCredentialsConfig();
   @ConfigDefBean
   public BigQueryProxyConfig proxyConfig = new BigQueryProxyConfig();
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Dataset",
      description = "Dataset name or an expression to obtain the dataset name from the record.",
      displayPosition = 109,
      group = "TABLE_DEFINITION",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public String datasetName;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Table",
      description = "Table name or an expression to obtain the table name from the record.",
      displayPosition = 110,
      group = "TABLE_DEFINITION",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class}
   )
   public String tableName;
   @ConfigDef(
      required = false,
      defaultValue = "true",
      type = Type.BOOLEAN,
      label = "Create Table",
      description = "Creates new tables in the database as needed.",
      displayPosition = 214,
      group = "TABLE_DEFINITION",
      dependencies = {@Dependency(
   configName = "^config.data.dataDriftEnabled",
   triggeredByValues = {"true"}
)}
   )
   public boolean tableAutoCreate;
   @ConfigDef(
      required = false,
      defaultValue = "true",
      type = Type.BOOLEAN,
      label = "Create Dataset",
      description = "Creates new datasets in the database as needed.",
      displayPosition = 216,
      group = "TABLE_DEFINITION",
      dependencies = {@Dependency(
   configName = "tableAutoCreate",
   triggeredByValues = {"true"}
)}
   )
   public boolean datasetAutoCreate;
   @ConfigDef(
      required = false,
      defaultValue = "false",
      type = Type.BOOLEAN,
      label = "Partition Table",
      description = "Creates table partitions in new tables based on the specified configuration.",
      displayPosition = 217,
      group = "TABLE_DEFINITION",
      dependencies = {@Dependency(
   configName = "tableAutoCreate",
   triggeredByValues = {"true"}
)}
   )
   public boolean partitionTable;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Partition Configuration",
      description = "Partition columns for the created tables.",
      displayPosition = 218,
      group = "TABLE_DEFINITION",
      dependencies = {@Dependency(
   configName = "partitionTable",
   triggeredByValues = {"true"}
)}
   )
   @ListBeanModel
   public List partitionConfigurationList = new ArrayList();
   private StageConfigs stage;
   private Target.Context context;
   private BigQueryDataConfigs dataConfigs;
   private BigQueryConfigContext bigQueryConfigContext;
   private boolean isTableElVar;
   private String normalizedTableName;
   private boolean isDatasetElVar;
   private String normalizedDatasetName;

   public String getDatabase() {
      return "";
   }

   public String getSchema() {
      return this.datasetName;
   }

   public String getTableName() {
      return this.tableName;
   }

   public String getRegionId() {
      return "";
   }

   public FileFormat getFileFormat() {
      return this.dataConfigs.getFileFormat();
   }

   public boolean isTableAutoCreate() {
      return this.dataConfigs.isDataDriftEnabled() && this.tableAutoCreate || !this.dataConfigs.isGenerateSchema();
   }

   public boolean isDatasetAutoCreate() {
      return this.isTableAutoCreate() && this.datasetAutoCreate;
   }

   public String getNormalizedDatasetName() {
      return this.normalizedDatasetName;
   }

   public String getNormalizedTableName() {
      return this.normalizedTableName;
   }

   public String getNormalizedTableReference() {
      return this.normalizedDatasetName + "." + this.normalizedTableName;
   }

   public boolean isPartitionTable() {
      return this.partitionTable;
   }

   public List getPartitionConfigurationList() {
      return this.partitionConfigurationList;
   }

   public Map getPartitionConfigurationMap() {
      return this.partitionConfigurationMap;
   }

   public String getStageUrl() {
      return this.stage.getStageUrl();
   }

   public boolean isTableElVar() {
      return this.isTableElVar;
   }

   public boolean isDatasetElVar() {
      return this.isDatasetElVar;
   }

   private String normalizeDatasetName() {
      this.normalizedDatasetName = this.normalizeEntityName(this.isDatasetElVar(), this.getSchema());
      return this.getNormalizedDatasetName();
   }

   private String normalizeTableName() {
      this.normalizedTableName = this.normalizeEntityName(this.isTableElVar(), this.getTableName());
      return this.getNormalizedTableName();
   }

   private String normalizeEntityName(boolean isElVar, String entityName) {
      String normalizedEntityName;
      if (isElVar) {
         normalizedEntityName = entityName;
      } else {
         String entityToRet = entityName.startsWith("\"") ? entityName.substring(1) : entityName;
         entityToRet = entityToRet.endsWith("\"") ? entityToRet.substring(0, entityToRet.length() - 1) : entityToRet;
         normalizedEntityName = entityToRet;
      }

      return normalizedEntityName;
   }

   public List init(Target.Context context, BigQueryDataConfigs dataConfigs) {
      this.context = context;
      this.dataConfigs = dataConfigs;
      List issues = new ArrayList();
      if (dataConfigs.isCdcData()) {
         if (context.getExecutionMode() != ExecutionMode.STANDALONE) {
            issues.add(context.createConfigIssue(Groups.DATA.name(), "config.data.cdcData", Errors.GOOGLE_BIGQUERY_05, new Object[0]));
         }

         if (context.getRunnerId() > 0) {
            issues.add(context.createConfigIssue(Groups.DATA.name(), "config.data.cdcData", Errors.GOOGLE_BIGQUERY_06, new Object[0]));
         }
      }

      if (dataConfigs.getFileFormat().equals(FileFormat.AVRO) && dataConfigs.isDataDriftEnabled()) {
         if (dataConfigs.getAvroFileFormatConfig().getAvroSchemaSource().equals(DestinationAvroSchemaSource.INLINE)) {
            issues.add(context.createConfigIssue(Groups.DATA.name(), "config.data.avroSchemaSource", Errors.GOOGLE_BIGQUERY_56, new Object[0]));
         } else if (dataConfigs.isAlwaysCreateVarcharColumns()) {
            issues.add(context.createConfigIssue(Groups.DATA.name(), "config.data.alwaysCreateStringColumns", Errors.GOOGLE_BIGQUERY_57, new Object[0]));
         }
      }

      if (context.getRunnerId() == 0) {
         BigQueryConfigContext.Builder bigQueryConfigContextBuilder = BigQueryConfigContext.builder();
         this.isDatasetElVar = EntityValidator.validateElVar(this.getSchema());
         context.getStageRunnerSharedMap().put("destinationConfig.isDatasetElVar", this.isDatasetElVar);
         context.getStageRunnerSharedMap().put("destinationConfig.normalizedDataset", this.normalizeDatasetName());
         this.isTableElVar = EntityValidator.validateElVar(this.getTableName());
         context.getStageRunnerSharedMap().put("destinationConfig.isTableElVar", this.isTableElVar);
         context.getStageRunnerSharedMap().put("destinationConfig.normalizedTable", this.normalizeTableName());
         if (issues.isEmpty() && this.proxyConfig.isEnableProxy()) {
            this.proxyConfig.init(context, issues);
         }

         if (issues.isEmpty()) {
            BigQuery bigQueryClient = BigQueryStagesCommon.getBigQueryService(context, this.credentials, this.proxyConfig, issues);
            if (issues.isEmpty()) {
               this.bigQueryApiHelper = new BigQueryApiHelper(bigQueryClient, dataConfigs);
               bigQueryConfigContextBuilder.setBigQueryApiHelper(this.bigQueryApiHelper);
            }
         }

         if (issues.isEmpty()) {
            issues.addAll(dataConfigs.getPKInformation(context, null));
         }

         if (issues.isEmpty()) {
            if (!this.isDatasetElVar() && !this.isTableElVar() && this.checkIfDatasetExists(issues)) {
               this.checkIfTableExists(issues);
            }

            if (this.isPartitionTable() && this.isTableAutoCreate()) {
               issues.addAll(this.validatePartitionsColumns(context));
            }

            if (issues.isEmpty()) {
               TableDefStore tableDefStore = new CacheTableDefStore(BigQueryTableDefStore.builder().setBigQueryApiHelper(this.bigQueryApiHelper).setDatabase(this.getDatabase()).setTableAutoCreate(this.isTableAutoCreate()).setDatasetAutoCreate(this.isDatasetAutoCreate()).setDataDriftEnabled(dataConfigs.isDataDriftEnabled()).setUpperCaseSchema(dataConfigs.isUpperCaseSchema()).setPartitionConfiguration(this.getPartitionConfigurationMap()).build());
               bigQueryConfigContextBuilder.setTableDefStore(tableDefStore);
               if (!this.isTableAutoCreate() && !this.isTableElVar() && !this.isDatasetElVar()) {
                  try {
                     tableDefStore.get(this.getNormalizedTableReference());
                  } catch (StageException var7) {
                     issues.add(context.createConfigIssue(Groups.DESTINATION.name(), null, Errors.GOOGLE_BIGQUERY_02, new Object[]{var7}));
                  }
               }
            }
         }

         if (issues.isEmpty()) {
            this.bigQueryConfigContext = bigQueryConfigContextBuilder.build();
            context.getStageRunnerSharedMap().put(BigQueryConfigContext.class.getName(), this.bigQueryConfigContext);
            context.getStageRunnerSharedMap().put("destinationConfig.tableAutoCreate", this.tableAutoCreate);
            context.getStageRunnerSharedMap().put("destinationConfig.datasetAutoCreate", this.datasetAutoCreate);
         }
      } else {
         this.bigQueryConfigContext = (BigQueryConfigContext)context.getStageRunnerSharedMap().get(BigQueryConfigContext.class.getName());
         if (this.bigQueryConfigContext == null) {
            issues.add(context.createConfigIssue(Groups.DESTINATION.name(), null, Errors.GOOGLE_BIGQUERY_09, new Object[]{"Configuration Context"}));
         } else {
            this.isTableElVar = (Boolean)context.getStageRunnerSharedMap().get("destinationConfig.isTableElVar");
            this.isDatasetElVar = (Boolean)context.getStageRunnerSharedMap().get("destinationConfig.isDatasetElVar");
            this.normalizedTableName = (String)context.getStageRunnerSharedMap().get("destinationConfig.normalizedTable");
            this.normalizedDatasetName = (String)context.getStageRunnerSharedMap().get("destinationConfig.normalizedDataset");
            this.tableAutoCreate = (Boolean)context.getStageRunnerSharedMap().get("destinationConfig.tableAutoCreate");
            this.datasetAutoCreate = (Boolean)context.getStageRunnerSharedMap().get("destinationConfig.datasetAutoCreate");
         }
      }

      return issues;
   }

   @VisibleForTesting
   List validatePartitionsColumns(Target.Context context) {
      List issues = new ArrayList();
      if (this.getPartitionConfigurationList().isEmpty()) {
         issues.add(context.createConfigIssue(Groups.TABLE_DEFINITION.name(), "config.destinationConfig.partitionConfigurationList", Errors.GOOGLE_BIGQUERY_40, new Object[0]));
      } else {
         Iterator var3 = this.getPartitionConfigurationList().iterator();

         while(var3.hasNext()) {
            BigQueryTablePartition element = (BigQueryTablePartition)var3.next();
            if (this.getPartitionConfigurationMap().containsKey(element.getTableReference())) {
               issues.add(context.createConfigIssue(Groups.TABLE_DEFINITION.name(), "config.destinationConfig.partitionConfigurationList", Errors.GOOGLE_BIGQUERY_42, new Object[]{element.isDefaultPartition() ? "Default Partition" : element.getTableReference()}));
            } else {
               this.getPartitionConfigurationMap().put(element.getTableReference(), element);
            }
         }

         if (!this.isTableElVar() && !this.isDatasetElVar() && !this.getPartitionConfigurationMap().containsKey(this.getNormalizedTableReference()) && !this.getPartitionConfigurationMap().containsKey("streamsets_default_partition_column_for_EL_tables")) {
            issues.add(context.createConfigIssue(Groups.TABLE_DEFINITION.name(), "config.destinationConfig.partitionConfigurationList", Errors.GOOGLE_BIGQUERY_41, new Object[0]));
         }
      }

      return issues;
   }

   private boolean checkIfDatasetExists(List issues) {
      boolean exists = false;
      Dataset dataset = this.bigQueryApiHelper.getBigQueryDataset(this.datasetName);
      if (dataset != null) {
         exists = true;
         this.datasetAutoCreate = false;
      } else if (!this.isDatasetAutoCreate()) {
         LOG.debug("Dataset does not exist and auto create dataset is not enabled.");
         issues.add(this.context.createConfigIssue(Groups.TABLE_DEFINITION.name(), "config.destinationConfig.datasetName", Errors.GOOGLE_BIGQUERY_48, new Object[]{this.getSchema()}));
      }

      return exists;
   }

   private boolean checkIfTableExists(List issues) {
      boolean exists = false;
      Table table = this.bigQueryApiHelper.getBigQueryTable(this.datasetName, this.tableName);
      if (table != null) {
         exists = true;
         this.tableAutoCreate = false;
      } else if (!this.isTableAutoCreate()) {
         LOG.debug("Table does not exist and auto create tables is not enabled.");
         issues.add(this.context.createConfigIssue(Groups.TABLE_DEFINITION.name(), "config.destinationConfig.tableName", Errors.GOOGLE_BIGQUERY_15, new Object[]{this.getTableName()}));
      }

      return exists;
   }

   public void destroy() {
      if (this.context != null && this.context.getRunnerId() == 0) {
         this.bigQueryConfigContext = null;
      }

   }

   public TableDefStore getTableDefStore() {
      return this.bigQueryConfigContext.getTableDefStore();
   }

   protected MergeTrigger getMergeTrigger(TargetDataConfigs dataConfigs) {
      MergeGenerator generator = BigQueryMergeGenerator.builder().setDataLoadingConfigs(this).setTablesKeyColumns(dataConfigs.getCdcKeyColumnsAllTables()).build();
      return new MergeTrigger(this.bigQueryConfigContext.getBigQueryApiHelper(), generator, this.getStageUrl());
   }

   protected BatchLoadTrigger getBatchLoadTrigger() {
      return new BatchLoadTrigger(this.bigQueryConfigContext.getBigQueryApiHelper(), this.getStageUrl());
   }

   public LoadTrigger getLoadTrigger(TargetDataConfigs dataConfigs) {
      return (LoadTrigger)(dataConfigs.isCdcData() ? this.getMergeTrigger(dataConfigs) : this.getBatchLoadTrigger());
   }

   public void setStageInformation(StageConfigs stage) {
      this.stage = stage;
   }
}
