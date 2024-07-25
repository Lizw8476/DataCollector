package com.streamsets.pipeline.lib.datawarehouse.azure;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.datawarehouse.error.AzureDataWarehouseErrors;
import com.streamsets.pipeline.stage.conf.datalake.AzureStageConfig;

public interface StageFilePurger {
   static Builder builder() {
      return new Builder();
   }

   void purge(String var1) throws StageException;

   public static class Builder {
      private AzureStageConfig azureStageConfig;
      private StageFileWriter stageFileWriter;

      public Builder setAzureStageConfigs(AzureStageConfig configs) {
         this.azureStageConfig = configs;
         return this;
      }

      public Builder setStageFileWriter(StageFileWriter stageFileWriter) {
         this.stageFileWriter = stageFileWriter;
         return this;
      }

      public StageFilePurger build() {
         Preconditions.checkNotNull(this.stageFileWriter, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_07.getMessage(), "stageFileWriter");
         Preconditions.checkNotNull(this.azureStageConfig, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_07.getMessage(), "azureStageConfig");
         return this.azureStageConfig.isPurgeDataFile() ? (stagedFile) -> {
            this.stageFileWriter.remoteCleanUp(stagedFile);
         } : (stagedFile) -> {
         };
      }
   }
}
