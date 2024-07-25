package com.streamsets.pipeline.stage.conf.datawarehouse;

public interface AzureDataWarehouseConfigs {
   String getDatabase();

   String getWarehouse();

   int getNumThreads();
}
