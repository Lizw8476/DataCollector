package com.streamsets.stage.config.definitions;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.stage.config.StageFileAccessor;
import java.util.List;

public interface StageConfigs {
   List init(Stage.Context var1, DataLoadingConfigs var2);

   void destroy();

   String getConnectionScheme();

   String getStageUrl();

   StageFileAccessor getStageFileAccessor(DataConfigs var1);

   String getFilePrefix();

   boolean isCompressed();

   boolean isPurgeFile();

   default String getLocalDirectory() {
      throw new UnsupportedOperationException();
   }

   default String getLocalPrefix() {
      throw new UnsupportedOperationException();
   }

   default String getS3Bucket() {
      throw new UnsupportedOperationException();
   }

   default String getS3Prefix() {
      throw new UnsupportedOperationException();
   }

   default String getAzureContainer() {
      throw new UnsupportedOperationException();
   }

   default String getAzurePrefix() {
      throw new UnsupportedOperationException();
   }

   default String getGCSBucket() {
      throw new UnsupportedOperationException();
   }

   default String getGCSBlobPrefix() {
      throw new UnsupportedOperationException();
   }

   default String getGCSProjectId() {
      throw new UnsupportedOperationException();
   }
}
