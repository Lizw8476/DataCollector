package com.streamsets.pipeline.stage.conf.datalake;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.lib.datawarehouse.azure.accessor.AzureAccessor;
import com.streamsets.pipeline.lib.datawarehouse.error.AzureDataWarehouseErrors;

public class AzureStageConfigContext {
   private String container;
   private AzureAccessor azureAccessor;

   public static Builder builder() {
      return new Builder();
   }

   public AzureStageConfigContext(String container, AzureAccessor azureAccessor) {
      this.container = container;
      this.azureAccessor = azureAccessor;
   }

   public String getContainer() {
      return this.container;
   }

   public AzureAccessor getAzureAccessor() {
      return this.azureAccessor;
   }

   public static class Builder {
      private String container;
      private AzureAccessor azureAccessor;

      public Builder setContainer(String container) {
         this.container = container;
         return this;
      }

      public Builder setAzureAccessor(AzureAccessor azureAccessor) {
         this.azureAccessor = azureAccessor;
         return this;
      }

      public AzureStageConfigContext build() {
         Preconditions.checkState(this.container != null, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_07.getMessage(), "container");
         Preconditions.checkState(this.azureAccessor != null, AzureDataWarehouseErrors.AZURE_DATA_WAREHOUSE_07.getMessage(), "azureAccessor");
         return new AzureStageConfigContext(this.container, this.azureAccessor);
      }
   }
}
