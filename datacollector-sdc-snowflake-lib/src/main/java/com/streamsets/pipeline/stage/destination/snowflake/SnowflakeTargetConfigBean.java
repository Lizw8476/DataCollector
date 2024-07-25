package com.streamsets.pipeline.stage.destination.snowflake;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.destination.snowflake.internal.SnowflakeInternalStageConfig;
import com.streamsets.pipeline.stage.destination.snowflake.utils.SnowflakeDriftGenerator;
import com.streamsets.pipeline.stage.destination.snowflake.utils.SnowflakeTableSplitter;
import com.streamsets.pipeline.stage.destination.snowflake.utils.SnowflakeTypeHandler;
import com.streamsets.pipeline.stage.lib.Errors;
import com.streamsets.stage.config.ColumnsNormalizer;
import com.streamsets.stage.config.StageFileAccessor;
import com.streamsets.stage.config.azure.blob.BlobStorageStageConfig;
import com.streamsets.stage.config.data.fileformat.FileFormat;
import com.streamsets.stage.config.definitions.StageConfigs;
import com.streamsets.stage.config.definitions.StageFilePurger;
import com.streamsets.stage.config.definitions.TableDefStore;
import com.streamsets.stage.config.definitions.TargetDataConfigs;
import com.streamsets.stage.config.gcs.GCSStageConfig;
import com.streamsets.stage.config.s3.S3StageConfig;
import com.streamsets.stage.config.triggers.LoadTrigger;
import com.streamsets.stage.config.utils.CdcRecordConsolidator;
import com.streamsets.stage.config.utils.DriftDetector;
import com.streamsets.stage.config.utils.RecordFilter;
import com.streamsets.stage.config.utils.RecordFormatter;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SnowflakeTargetConfigBean {
   private static final Logger LOG = LoggerFactory.getLogger(SnowflakeTargetConfigBean.class);
   @ConfigDefBean
   public SnowflakeTargetDataConfig data;
   @ConfigDefBean
   public SnowflakeTargetConfig snowflake;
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
   private Target.Context context;

   public TargetDataConfigs getDataConfigs() {
      return this.data;
   }

   public SnowflakeTargetConfig getSnowflakeConfigs() {
      return this.snowflake;
   }

   public List init(Target.Context context) {
      this.context = context;
      List issues = new ArrayList();
      if (context.getRunnerId() == 0) {
         context.getStageRunnerSharedMap().put("snowflake.target.dataConfig", this.data);
      } else {
         this.data = (SnowflakeTargetDataConfig)context.getStageRunnerSharedMap().get("snowflake.target.dataConfig");
      }

      if (this.data.cdcData && this.snowflake.usePipe) {
         issues.add(context.createConfigIssue("DATA", "config.data.cdcData", Errors.SNOWFLAKE_53, new Object[0]));
      }

      if (issues.isEmpty()) {
         issues.addAll(this.snowflake.init(context, this.data, this.stageLocation));
      }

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
         if (this.stage.isPurgeFile() && this.snowflake.isUsePipe() && !this.data.isCdcData()) {
            issues.add(context.createConfigIssue("STAGE", "config.snowflake.purgeDataFile", Errors.SNOWFLAKE_43, new Object[0]));
         }

         if (this.stage.isCompressed() && this.getDataConfigs().getFileFormat() == FileFormat.PARQUET) {
            issues.add(context.createConfigIssue("STAGE", "config.stage.compressed", Errors.SNOWFLAKE_84, new Object[0]));
         }
      }

      return issues;
   }

   public void destroy() {
      if (this.stage != null) {
         this.stage.destroy();
         this.stage = null;
      }

      if (this.snowflake != null) {
         this.snowflake.destroy(!this.snowflake.isPipeAutoCreate());
         this.snowflake = null;
      }

      if (this.data != null) {
         this.data.destroy();
         this.data = null;
      }

   }

   public TableDefStore getTableDefStore() {
      return this.snowflake.getTableDefStore();
   }

   public LoadTrigger getLoadTrigger() {
      return this.snowflake.getLoadTrigger(this.getDataConfigs(), this.stageLocation);
   }

   public RecordFilter getRecordFilter() {
      return RecordFilter.builder().setContext(this.context).setDataConfigs(this.getDataConfigs()).build();
   }

   public SnowflakeTableSplitter getTableSplitter() {
      return SnowflakeTableSplitter.builder().setContext(this.context).setSnowflakeTargetConfigs(this.getSnowflakeConfigs()).setTableDefStore(this.getTableDefStore()).setIsUpperCaseSchema(this.data.isUpperCaseSchema()).setErrorRecordHandler(new DefaultErrorRecordHandler(this.context)).build();
   }

   public ColumnsNormalizer getColumnsNormalizer() {
      return ColumnsNormalizer.builder().setDataConfigs(this.getDataConfigs()).build();
   }

   public CdcRecordConsolidator getCdcRecordConsolidator() {
      return this.getDataConfigs().isCdcData() ? CdcRecordConsolidator.builder().setContext(this.context).setDataConfigs(this.getDataConfigs()).build() : null;
   }

   public DriftDetector.Builder getDriftDetectorBuilder() {
      return !this.snowflake.isDataDriftEnabled() && (!this.getSnowflakeConfigs().isUsePipe() || !this.getSnowflakeConfigs().isTableAutoCreate()) ? null : DriftDetector.builder().setContext(this.context).setDataConfigs(this.getDataConfigs()).setDriftGenerator(new SnowflakeDriftGenerator());
   }

   public RecordFormatter.Builder getRecordFormatterBuilder() {
      return RecordFormatter.builder().setContext(this.context).setErrorRecordHandler(new DefaultErrorRecordHandler(this.context)).setDataConfigs(this.getDataConfigs()).setTypeHandler(SnowflakeTypeHandler.getInstance());
   }

   public StageFileAccessor createStageFileAccessor() {
      return this.stage.getStageFileAccessor(this.getDataConfigs());
   }

   public StageFilePurger getStageFilePurger() {
      return StageFilePurger.builder().setDataConfigs(this.getDataConfigs()).setPurgeFile(this.stage.isPurgeFile()).setStageFileAccessor(this.createStageFileAccessor()).build();
   }

   public int getNumThreads() {
      return this.snowflake.getNumThreads();
   }
}
