package com.streamsets.pipeline.stage.origin.snowflake;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.destination.snowflake.StageLocation;
import com.streamsets.pipeline.stage.destination.snowflake.internal.SnowflakeInternalStageConfig;
import com.streamsets.pipeline.stage.destination.snowflake.triggers.SnowflakeCopyIntoGenerator;
import com.streamsets.pipeline.stage.lib.Errors;
import com.streamsets.pipeline.stage.origin.snowflake.triggers.SnowflakeBulkCopyIntoGenerator;
import com.streamsets.stage.config.StageFileAccessor;
import com.streamsets.stage.config.azure.blob.BlobStorageStageConfig;
import com.streamsets.stage.config.definitions.DataConfigs;
import com.streamsets.stage.config.definitions.StageConfigs;
import com.streamsets.stage.config.definitions.StageFilePurger;
import com.streamsets.stage.config.definitions.TableDef;
import com.streamsets.stage.config.definitions.TableDefStore;
import com.streamsets.stage.config.gcs.GCSStageConfig;
import com.streamsets.stage.config.s3.S3StageConfig;
import com.streamsets.stage.config.triggers.CopyIntoTrigger;
import com.streamsets.stage.config.triggers.LoadTrigger;
import com.streamsets.stage.config.utils.DataSourceOperator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SnowflakeBulkSourceConfigBean {
   private static final Logger LOG = LoggerFactory.getLogger(SnowflakeBulkSourceConfigBean.class);
   private static final String GEOGRAPHY_OUTPUT_FORMAT = "WKT";
   @ConfigDefBean
   public SnowflakeSourceDataConfig data = new SnowflakeSourceDataConfig();
   @ConfigDefBean
   public SnowflakeBulkSourceConfig snowflake;
   @ConfigDef(
      required = true,
      defaultValue = "INTERNAL",
      type = Type.MODEL,
      label = "Stage Location",
      displayPosition = -1000,
      group = "STAGE"
   )
   @ValueChooserModel(StageLocationChooserValues.class)
   public StageLocation stageLocation;
   @ConfigDefBean(
      groups = {"STAGE", "STAGE_ADVANCED"},
      dependencies = {@Dependency(
   configName = "stageLocation",
   triggeredByValues = {"AWS_S3"}
)}
   )
   public S3StageConfig s3Stage;
   @ConfigDefBean(
      groups = {"STAGE", "STAGE_ADVANCED"},
      dependencies = {@Dependency(
   configName = "stageLocation",
   triggeredByValues = {"BLOB_STORAGE"}
)}
   )
   public BlobStorageStageConfig blobStorageStage;
   @ConfigDefBean(
      groups = {"STAGE"},
      dependencies = {@Dependency(
   configName = "stageLocation",
   triggeredByValues = {"GCS"}
)}
   )
   public GCSStageConfig gcsStage;
   @ConfigDefBean(
      groups = {"STAGE"},
      dependencies = {@Dependency(
   configName = "stageLocation",
   triggeredByValues = {"INTERNAL"}
)}
   )
   public SnowflakeInternalStageConfig snowflakeInternalStage;
   protected StageConfigs stage;

   public DataConfigs getDataConfigs() {
      return this.data;
   }

   public StageConfigs getStageConfig() {
      return this.stage;
   }

   public String getGeographyOutputFormat() {
      return "WKT";
   }

   public List init(PushSource.Context context) {
      List issues = this.snowflake.init(context, this.data, this.stageLocation);
      if (issues.isEmpty()) {
         switch (this.stageLocation) {
            case AWS_S3:
               this.s3Stage.setConnectionScheme("s3://%s");
               this.stage = this.s3Stage;
               break;
            case BLOB_STORAGE:
               this.blobStorageStage.setConnectionScheme("azure://%s");
               this.stage = this.blobStorageStage;
               break;
            case GCS:
               this.gcsStage.setConnectionScheme("gs://%s");
               this.stage = this.gcsStage;
               break;
            case INTERNAL:
               this.stage = this.snowflakeInternalStage;
               break;
            default:
               LOG.error(ErrorLogFormatter.formatError(Errors.SNOWFLAKE_15, new Object[]{this.stageLocation}));
               issues.add(context.createConfigIssue("STAGE", "stageLocation", Errors.SNOWFLAKE_15, new Object[]{this.stageLocation}));
         }

         issues.addAll(this.stage.init(context, this.snowflake));
      }

      return issues;
   }

   public void destroy() {
      if (this.stage != null) {
         this.stage.destroy();
         this.stage = null;
      }

      if (this.snowflake != null) {
         this.snowflake.destroy(true);
         this.snowflake = null;
      }

   }

   public TableDefStore getTableDefStore() {
      return this.snowflake.getTableDefStore();
   }

   public TableDefStore getViewDefStore() {
      return this.snowflake.getViewDefStore();
   }

   public LoadTrigger getLoadTrigger(TableDef tableDef, String whereClause, boolean isCompressed) {
      SnowflakeCopyIntoGenerator copyIntoGenerator = SnowflakeBulkCopyIntoGenerator.builder().setTableDef(tableDef).setWhereClause(whereClause).setIsCompressed(isCompressed).setSnowflakeConfigs(this.snowflake).setDataConfigs(this.getDataConfigs()).build();
      CopyIntoTrigger.QueryExecutor queryExecutor = (copyIntoSQL) -> {
         return this.getDataSourceOperator().query(copyIntoSQL).executeQuery();
      };
      return new CopyIntoTrigger(queryExecutor, copyIntoGenerator, "rows_unloaded");
   }

   public StageFilePurger getStageFilePurger() {
      return StageFilePurger.builder().setDataConfigs(this.getDataConfigs()).setPurgeFile(this.stage.isPurgeFile()).setStageFileAccessor(this.createStageFileAccessor()).build();
   }

   public int getNumThreads() {
      return this.snowflake.getNumThreads();
   }

   public StageFileAccessor createStageFileAccessor() {
      return this.stage.getStageFileAccessor(this.getDataConfigs());
   }

   DataSourceOperator getDataSourceOperator() {
      return this.snowflake.getDataSourceOperator();
   }

   String getShowTablesDdl(String tableNameInclusionPattern) {
      return this.snowflake.getShowTablesDdl(tableNameInclusionPattern);
   }

   String getShowViewsDdl(String viewNameInclusionPattern) {
      return this.snowflake.getShowViewsDdl(viewNameInclusionPattern);
   }
}
