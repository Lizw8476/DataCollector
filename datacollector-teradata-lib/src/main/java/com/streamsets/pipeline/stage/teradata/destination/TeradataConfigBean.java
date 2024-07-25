package com.streamsets.pipeline.stage.teradata.destination;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.teradata.destination.utils.TeradataDriftGenerator;
import com.streamsets.pipeline.stage.teradata.destination.utils.TeradataTableSplitter;
import com.streamsets.pipeline.stage.teradata.destination.utils.TeradataTypeHandler;
import com.streamsets.stage.config.ColumnsNormalizer;
import com.streamsets.stage.config.StageFileAccessor;
import com.streamsets.stage.config.azure.blob.BlobStorageStageConfig;
import com.streamsets.stage.config.azure.datalake.DataLakeGen2StageConfig;
import com.streamsets.stage.config.data.fileformat.FileFormat;
import com.streamsets.stage.config.definitions.StageConfigs;
import com.streamsets.stage.config.definitions.TableDefStore;
import com.streamsets.stage.config.definitions.TargetDataConfigs;
import com.streamsets.stage.config.gcs.GCSStageConfig;
import com.streamsets.stage.config.local.LocalStageConfig;
import com.streamsets.stage.config.s3.S3StageConfig;
import com.streamsets.stage.config.triggers.LoadTrigger;
import com.streamsets.stage.config.utils.CdcRecordConsolidator;
import com.streamsets.stage.config.utils.DriftDetector;
import com.streamsets.stage.config.utils.RecordFilter;
import com.streamsets.stage.config.utils.RecordFormatter;
import java.util.ArrayList;
import java.util.List;

public class TeradataConfigBean {
   @ConfigDefBean
   public TeradataDataConfig data;
   @ConfigDefBean
   public TeradataDestinationConfig destinationConfig;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Staging Location",
      description = "Location to stage the pipeline data in text files",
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
      groups = {"STAGE"},
      dependencies = {@Dependency(
   configName = "stageLocation",
   triggeredByValues = {"ADLS_GEN2"}
)}
   )
   public DataLakeGen2StageConfig dataLakeGen2Stage;
   @ConfigDefBean(
      groups = {"STAGE"},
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
   triggeredByValues = {"LOCAL"}
)}
   )
   public LocalStageConfig localStage;
   private StageConfigs stage;
   private Target.Context context;
   private ErrorRecordHandler errorRecordHandler;

   public TargetDataConfigs getDataConfigs() {
      return this.data;
   }

   public StageConfigs getStageConfigs() {
      return this.stage;
   }

   public TeradataDestinationConfig getDestinationConfig() {
      return this.destinationConfig;
   }

   public List init(Target.Context context) {
      this.context = context;
      List issues = new ArrayList();
      if (context.getRunnerId() == 0) {
         context.getStageRunnerSharedMap().put("teradata.target.dataConfig", this.data);
      } else {
         this.data = (TeradataDataConfig)context.getStageRunnerSharedMap().get("teradata.target.dataConfig");
      }

      if (this.destinationConfig.isTableAutoCreate() && !this.data.isDataDriftEnabled()) {
         issues.add(context.createConfigIssue("DESTINATION", "config.destinationConfig.tableAutoCreate", Errors.TERADATA_18, new Object[0]));
      }

      if (issues.isEmpty()) {
         issues.addAll(this.destinationConfig.init(context, this.data, this.stageLocation));
      }

      if (issues.isEmpty()) {
         switch (this.stageLocation) {
            case AWS_S3:
               this.s3Stage.setConnectionScheme("/s3/%s.s3.amazonaws.com/");
               this.stage = this.s3Stage;
               break;
            case ADLS_GEN2:
               this.dataLakeGen2Stage.setConnectionScheme("/az/%s/");
               this.stage = this.dataLakeGen2Stage;
               break;
            case BLOB_STORAGE:
               this.blobStorageStage.setConnectionScheme("/az/%s/");
               this.stage = this.blobStorageStage;
               break;
            case GCS:
               this.gcsStage.setConnectionScheme("/gs/storage.googleapis.com/%s/");
               this.stage = this.gcsStage;
               break;
            case LOCAL:
               this.stage = this.localStage;
               break;
            default:
               issues.add(context.createConfigIssue("STAGE", "stageLocation", Errors.TERADATA_19, new Object[]{this.stageLocation}));
         }

         this.destinationConfig.setStageInformation(this.stage);
         issues.addAll(this.stage.init(context, this.destinationConfig));
         if (this.destinationConfig.getFileFormat() == FileFormat.PARQUET && this.stage.isCompressed()) {
            issues.add(context.createConfigIssue("DESTINATION", "config.data.fileFormat", Errors.TERADATA_07, new Object[0]));
         } else if (this.stageLocation == StageLocation.LOCAL) {
            if (this.data.getFileFormat() != FileFormat.CSV) {
               issues.add(context.createConfigIssue(Groups.STAGE.name(), "config.data.fileFormat", Errors.TERADATA_04, new Object[0]));
            }

            if (this.stage.isCompressed()) {
               issues.add(context.createConfigIssue(Groups.STAGE.name(), "config.data.fileFormat", Errors.TERADATA_08, new Object[0]));
            }
         }
      }

      if (issues.isEmpty()) {
         this.errorRecordHandler = new DefaultErrorRecordHandler(context);
      }

      return issues;
   }

   public void destroy() {
      if (this.stage != null) {
         this.stage.destroy();
         this.stage = null;
      }

      if (this.destinationConfig != null) {
         this.destinationConfig.destroy();
         this.destinationConfig = null;
      }

   }

   public TableDefStore getTableDefStore() {
      return this.destinationConfig.getTableDefStore();
   }

   public LoadTrigger getLoadTrigger() {
      return this.destinationConfig.getLoadTrigger(this.getDataConfigs());
   }

   public RecordFilter getRecordFilter() {
      return RecordFilter.builder().setContext(this.context).setDataConfigs(this.getDataConfigs()).build();
   }

   public TeradataTableSplitter getTableSplitter() {
      return TeradataTableSplitter.builder().setContext(this.context).setTeradataConfigs(this.getDestinationConfig()).setTableDefStore(this.getTableDefStore()).setErrorRecordHandler(this.errorRecordHandler).build();
   }

   public ColumnsNormalizer getColumnsNormalizer() {
      return ColumnsNormalizer.builder().setDataConfigs(this.getDataConfigs()).build();
   }

   public CdcRecordConsolidator getCdcRecordConsolidator() {
      return this.getDataConfigs().isCdcData() ? CdcRecordConsolidator.builder().setContext(this.context).setDataConfigs(this.getDataConfigs()).build() : null;
   }

   public DriftDetector.Builder getDriftDetectorBuilder() {
      return this.getDataConfigs().isDataDriftEnabled() ? DriftDetector.builder().setContext(this.context).setDataConfigs(this.getDataConfigs()).setDriftGenerator(new TeradataDriftGenerator(this.errorRecordHandler)) : null;
   }

   public RecordFormatter.Builder getRecordFormatterBuilder() {
      return RecordFormatter.builder().setContext(this.context).setErrorRecordHandler(new DefaultErrorRecordHandler(this.context)).setDataConfigs(this.getDataConfigs()).setTypeHandler(TeradataTypeHandler.getInstance());
   }

   public StageFileAccessor createStageFileAccessor() {
      return this.stage.getStageFileAccessor(this.getDataConfigs());
   }

   public int getNumThreads() {
      return this.destinationConfig.getNumThreads();
   }
}
