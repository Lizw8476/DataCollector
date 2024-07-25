package com.streamsets.stage.config.definitions;

import com.streamsets.stage.config.data.fileformat.FileFormat;

public interface DataLoadingConfigs {
   String getDatabase();

   String getSchema();

   String getTableName();

   String getStageUrl();

   String getRegionId();

   FileFormat getFileFormat();

   int getNumThreads();
}
