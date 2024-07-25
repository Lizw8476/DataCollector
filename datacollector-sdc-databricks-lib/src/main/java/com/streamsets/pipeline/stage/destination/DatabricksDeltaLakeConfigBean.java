package com.streamsets.pipeline.stage.destination;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.config.StageDriverProperties;
import com.streamsets.pipeline.stage.destination.utils.DatabricksDeltaLakeDriftGenerator;
import com.streamsets.pipeline.stage.destination.utils.DatabricksTableSplitter;
import com.streamsets.pipeline.stage.destination.utils.DatabricksTypeHandler;
import com.streamsets.stage.config.ColumnsNormalizer;
import com.streamsets.stage.config.StageFileAccessor;
import com.streamsets.stage.config.azure.datalake.DataLakeGen2StageConfig;
import com.streamsets.stage.config.definitions.StageConfigs;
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

public class DatabricksDeltaLakeConfigBean {
   static final String BASE_CONFIG_PATH = "config";
   private static final String STAGE_LOCATION_PATH = "config.stageLocation";
   @ConfigDefBean
   public DeltaLakeDataConfig data;
   @ConfigDefBean
   public DatabricksDeltaLakeDestinationConfig destinationConfig;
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
   triggeredByValues = {"GCS"}
)}
   )
   public GCSStageConfig gcsStage;
   private StageConfigs stage;
   private Target.Context context;
   private ErrorRecordHandler errorRecordHandler;

   public TargetDataConfigs getDataConfigs() {
      return this.data;
   }

   public StageConfigs getStageConfigs() {
      return this.stage;
   }

   public DatabricksDeltaLakeDestinationConfig getDestinationConfig() {
      return this.destinationConfig;
   }

   public List init(Target.Context context) {
      this.context = context;
      List issues = new ArrayList();
      if (context.getRunnerId() == 0) {
         context.getStageRunnerSharedMap().put("databricks.target.dataConfig", this.data);
      } else {
         this.data = (DeltaLakeDataConfig)context.getStageRunnerSharedMap().get("databricks.target.dataConfig");
      }

      if (this.destinationConfig.isTableAutoCreate() && !this.data.isDataDriftEnabled()) {
         issues.add(context.createConfigIssue("DESTINATION", "config.destinationConfig.tableAutoCreate", DatabricksErrors.DELTA_LAKE_18, new Object[0]));
      }

      if (!this.data.rowFieldPath.startsWith("/") && !this.data.rowFieldPath.startsWith("[")) {
         issues.add(context.createConfigIssue("DATA", "config.data.rowFieldPath", DatabricksErrors.DELTA_LAKE_55, new Object[0]));
      }

      if (issues.isEmpty()) {
         this.destinationConfig.addStageDriverProperties(StageDriverProperties.get(this.stageLocation.name(), this.dataLakeGen2Stage.connection, this.s3Stage.connection));
         issues.addAll(this.destinationConfig.init(context, this.data));
      }

      if (issues.isEmpty()) {
         switch (this.stageLocation) {
            case AWS_S3:
               this.s3Stage.setConnectionScheme("s3a://%s");
               this.stage = this.s3Stage;
               break;
            case ADLS_GEN2:
               this.dataLakeGen2Stage.setConnectionScheme("abfss://%s");
               this.stage = this.dataLakeGen2Stage;
               break;
            case GCS:
               this.gcsStage.setConnectionScheme("gs://%s");
               this.stage = this.gcsStage;
               break;
            default:
               issues.add(context.createConfigIssue("STAGE", "config.stageLocation", DatabricksErrors.DELTA_LAKE_19, new Object[]{this.stageLocation}));
         }

         this.destinationConfig.setStageInformation(this.stage);
         issues.addAll(this.stage.init(context, this.destinationConfig));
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

   public DatabricksTableSplitter getTableSplitter() {
      return DatabricksTableSplitter.builder().setContext(this.context).setDatabricksDeltaLakeConfigs(this.getDestinationConfig()).setTableDefStore(this.getTableDefStore()).setErrorRecordHandler(this.errorRecordHandler).build();
   }

   public ColumnsNormalizer getColumnsNormalizer() {
      return ColumnsNormalizer.builder().setDataConfigs(this.getDataConfigs()).build();
   }

   public CdcRecordConsolidator getCdcRecordConsolidator() {
      return this.getDataConfigs().isCdcData() ? CdcRecordConsolidator.builder().setContext(this.context).setDataConfigs(this.getDataConfigs()).build() : null;
   }

   public DriftDetector.Builder getDriftDetectorBuilder() {
      return this.getDataConfigs().isDataDriftEnabled() ? DriftDetector.builder().setContext(this.context).setDataConfigs(this.getDataConfigs()).setDriftGenerator(new DatabricksDeltaLakeDriftGenerator(this.errorRecordHandler)) : null;
   }

   public RecordFormatter.Builder getRecordFormatterBuilder() {
      return RecordFormatter.builder().setContext(this.context).setErrorRecordHandler(new DefaultErrorRecordHandler(this.context)).setDataConfigs(this.getDataConfigs()).setTypeHandler(DatabricksTypeHandler.getInstance());
   }

   public StageFileAccessor createStageFileAccessor() {
      return this.stage.getStageFileAccessor(this.getDataConfigs());
   }

   public int getNumThreads() {
      return this.destinationConfig.getNumThreads();
   }
}
