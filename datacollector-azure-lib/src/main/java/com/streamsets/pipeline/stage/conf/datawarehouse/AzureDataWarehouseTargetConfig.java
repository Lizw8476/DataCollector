package com.streamsets.pipeline.stage.conf.datawarehouse;

import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.lib.datawarehouse.azure.StageFilePurger;
import com.streamsets.pipeline.lib.datawarehouse.azure.StageFileWriter;
import com.streamsets.pipeline.lib.datawarehouse.drift.DriftDetector;
import com.streamsets.pipeline.lib.datawarehouse.record.RecordFilter;
import com.streamsets.pipeline.lib.datawarehouse.record.RecordFormatter;
import com.streamsets.pipeline.lib.datawarehouse.sql.LoadTrigger;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.ColumnsNormalizer;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.splitter.TableSplitter;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.store.TableDefStore;
import com.streamsets.pipeline.lib.datawarehouse.utils.CdcRecordConsolidator;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.conf.datalake.AzureStageConfig;
import com.streamsets.pipeline.stage.conf.datalake.StagingToDwhConfig;
import java.util.List;

public class AzureDataWarehouseTargetConfig {
   @ConfigDefBean
   public AzureDataWarehouseConfig dataWarehouseConfig;
   @ConfigDefBean
   public AzureStageConfig azureStage;
   @ConfigDefBean
   private StageConfig stage;
   @ConfigDefBean
   public DataConfigs dataConfigs;
   @ConfigDefBean
   public StagingToDwhConfig stagingToDwhConfig;
   private ErrorRecordHandler errorRecordHandler;
   private Target.Context context;

   public StageConfigs getStageConfigs() {
      return this.stage;
   }

   public List init(Target.Context context) {
      this.context = context;
      if (context.getRunnerId() == 0) {
         context.getStageRunnerSharedMap().put("azure.target.dataConfig", this.dataConfigs);
      } else {
         this.dataConfigs = (DataConfigs)context.getStageRunnerSharedMap().get("azure.target.dataConfig");
      }

      List issues = this.dataWarehouseConfig.init(context, this.dataConfigs);
      if (issues.isEmpty()) {
         this.azureStage.setGovernmentAccount(this.dataWarehouseConfig.isGovernmentAccount());
         this.stage = this.azureStage;
         issues.addAll(this.stage.init(context, this.dataWarehouseConfig));
      }

      if (issues.isEmpty()) {
         issues.addAll(this.stagingToDwhConfig.init(context, this.azureStage, this.dataWarehouseConfig));
         this.errorRecordHandler = new DefaultErrorRecordHandler(context);
      }

      return issues;
   }

   public void destroy() {
      if (this.stage != null) {
         this.stage.destroy();
         this.stage = null;
      }

      if (this.dataWarehouseConfig != null) {
         this.dataWarehouseConfig.destroy();
         this.dataWarehouseConfig = null;
      }

   }

   public LoadTrigger getLoadTrigger() {
      return this.dataWarehouseConfig.getLoadTrigger(this.azureStage, this.stagingToDwhConfig);
   }

   public RecordFilter getRecordFilter() {
      return RecordFilter.builder().setContext(this.context).setDataConfigs(this.dataConfigs).setErrorRecordHandler(this.errorRecordHandler).build();
   }

   public ColumnsNormalizer getColumnsNormalizer() {
      return ColumnsNormalizer.builder().setDataConfigs(this.dataConfigs).setTableConfigs(this.dataWarehouseConfig.tableConfig).build();
   }

   public RecordFormatter.Builder getRecordFormatterBuilder() {
      return RecordFormatter.builder().setContext(this.context).setDataConfigs(this.dataConfigs).setTableConfigs(this.dataWarehouseConfig.tableConfig);
   }

   public StageFileWriter createStageFileWriter() {
      return this.stage.getStageWriter(this.dataConfigs, this.getStageConfigs());
   }

   public StageFilePurger getStageFilePurger() {
      return StageFilePurger.builder().setAzureStageConfigs(this.azureStage).setStageFileWriter(this.createStageFileWriter()).build();
   }

   public DriftDetector.Builder getDriftDetectorBuilder() {
      return DriftDetector.builder().setContext(this.context).setDataConfigs(this.dataConfigs).setTableConfigs(this.dataWarehouseConfig.tableConfig).setErrorRecordHandler(this.errorRecordHandler);
   }

   public TableDefStore getTableDefStore() {
      return this.dataWarehouseConfig.getTableDefStore();
   }

   public int getNumThreads() {
      return this.dataWarehouseConfig.getNumThreads();
   }

   public TableSplitter getTableSplitter() {
      return TableSplitter.builder().setContext(this.context).setTableConfigs(this.dataWarehouseConfig.tableConfig).setTableDefStore(this.getTableDefStore()).setErrorRecordHandler(this.errorRecordHandler).build();
   }

   public CdcRecordConsolidator getCdcRecordConsolidator() {
      return this.dataConfigs.isCdcData() ? CdcRecordConsolidator.builder().setContext(this.context).setDataConfigs(this.dataConfigs).setErrorRecordHandler(this.errorRecordHandler).build() : null;
   }
}
