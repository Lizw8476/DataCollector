package com.streamsets.pipeline.stage.conf.datawarehouse;

import com.streamsets.pipeline.api.StageException;

public interface StageConfigs {
   default String getAzureContainer() throws StageException {
      throw new UnsupportedOperationException();
   }

   default String getAzureBlobPrefix() {
      throw new UnsupportedOperationException();
   }

   String getFilePrefix();

   String getFilePath();
}
