package com.streamsets.pipeline.stage.bigquery.enterprise.destination;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.utils.BigQueryDriftGenerator;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.utils.BigQueryTableSplitter;
import com.streamsets.pipeline.stage.bigquery.enterprise.destination.utils.BigQueryTypeHandler;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.stage.config.ColumnsNormalizer;
import com.streamsets.stage.config.StageFileAccessor;
import com.streamsets.stage.config.definitions.StageConfigs;
import com.streamsets.stage.config.definitions.StageFilePurger;
import com.streamsets.stage.config.definitions.TableDefStore;
import com.streamsets.stage.config.definitions.TargetDataConfigs;
import com.streamsets.stage.config.gcs.GCSStageConfig;
import com.streamsets.stage.config.triggers.LoadTrigger;
import com.streamsets.stage.config.utils.CdcRecordConsolidator;
import com.streamsets.stage.config.utils.DriftDetector;
import com.streamsets.stage.config.utils.RecordFilter;
import com.streamsets.stage.config.utils.RecordFormatter;
import java.util.ArrayList;
import java.util.List;

public class BigQueryConfigBean {
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "GCS",
      label = "Staging Location",
      description = "Location to stage the pipeline data in text files.",
      displayPosition = 5,
      group = "STAGE"
   )
   @ValueChooserModel(StageLocationChooserValues.class)
   public StageLocation stageLocation;
   @ConfigDefBean
   public BigQueryDataConfigs data;
   @ConfigDefBean
   public BigQueryConfig destinationConfig;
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

   public BigQueryConfigBean() {
      this.stageLocation = StageLocation.GCS;
   }

   public TargetDataConfigs getDataConfigs() {
      return this.data;
   }

   public BigQueryConfig getDestinationConfig() {
      return this.destinationConfig;
   }

   public StageConfigs getStage() {
      return this.stage;
   }

   public List init(Target.Context context) {
      this.context = context;
      List issues = new ArrayList();
      if (context.getRunnerId() == 0) {
         if (!this.data.isGenerateSchema() && this.data.isDataDriftEnabled()) {
            issues.add(context.createConfigIssue("TABLE_DEFINITION", "config.data.dataDriftEnabled", Errors.GOOGLE_BIGQUERY_60, new Object[0]));
         }

         if (!this.data.isGenerateSchema() && this.data.isCdcData()) {
            issues.add(context.createConfigIssue("DATA", "config.data.cdcData", Errors.GOOGLE_BIGQUERY_62, new Object[0]));
         }

         if (!this.data.isGenerateSchema() && this.data.isAlwaysCreateVarcharColumns()) {
            issues.add(context.createConfigIssue("TABLE_DEFINITION", "config.data.alwaysCreateStringColumns", Errors.GOOGLE_BIGQUERY_58, new Object[0]));
         }

         context.getStageRunnerSharedMap().put("bigquery.target.dataConfig", this.data);
      } else {
         this.data = (BigQueryDataConfigs)context.getStageRunnerSharedMap().get("bigquery.target.dataConfig");
      }

      if (issues.isEmpty()) {
         issues.addAll(this.destinationConfig.init(context, this.data));
      }

      if (issues.isEmpty()) {
         switch (this.stageLocation) {
            case GCS:
               this.gcsStage.setConnectionScheme("gs://%s");
               this.stage = this.gcsStage;
               break;
            default:
               issues.add(context.createConfigIssue("DESTINATION", "config.stageLocation", Errors.GOOGLE_BIGQUERY_19, new Object[]{this.stageLocation}));
         }

         this.destinationConfig.setStageInformation(this.stage);
         issues.addAll(this.stage.init(context, this.destinationConfig));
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

   public BigQueryTableSplitter getTableSplitter() {
      return BigQueryTableSplitter.builder().setContext(this.context).setGoogleBigQueryConfigs(this.getDestinationConfig()).setTableDefStore(this.getTableDefStore()).build();
   }

   public ColumnsNormalizer getColumnsNormalizer() {
      return ColumnsNormalizer.builder().setDataConfigs(this.getDataConfigs()).build();
   }

   public CdcRecordConsolidator getCdcRecordConsolidator() {
      return this.getDataConfigs().isCdcData() ? CdcRecordConsolidator.builder().setContext(this.context).setDataConfigs(this.getDataConfigs()).build() : null;
   }

   public DriftDetector.Builder getDriftDetectorBuilder() {
      return !this.getDataConfigs().isDataDriftEnabled() && !this.getDestinationConfig().isTableAutoCreate() ? null : DriftDetector.builder().setContext(this.context).setDataConfigs(this.getDataConfigs()).setDriftGenerator(new BigQueryDriftGenerator());
   }

   public RecordFormatter.Builder getRecordFormatterBuilder() {
      return RecordFormatter.builder().setContext(this.context).setErrorRecordHandler(new DefaultErrorRecordHandler(this.context)).setDataConfigs(this.getDataConfigs()).setTypeHandler(BigQueryTypeHandler.getInstance());
   }

   public StageFileAccessor createStageFileAccessor() {
      return this.stage.getStageFileAccessor(this.getDataConfigs());
   }

   public StageFilePurger getStageFilePurger() {
      return StageFilePurger.builder().setDataConfigs(this.getDataConfigs()).setPurgeFile(this.stage.isPurgeFile()).setStageFileAccessor(this.createStageFileAccessor()).build();
   }

   public int getNumThreads() {
      return this.destinationConfig.getNumThreads();
   }
}
