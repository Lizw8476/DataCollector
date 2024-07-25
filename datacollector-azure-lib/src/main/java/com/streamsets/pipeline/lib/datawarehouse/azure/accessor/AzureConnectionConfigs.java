package com.streamsets.pipeline.lib.datawarehouse.azure.accessor;

import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.conf.datalake.AzureStorageType;

public interface AzureConnectionConfigs {
   String getAzureServiceUrl() throws StageException;

   AzureStorageType getStorageType();
}
