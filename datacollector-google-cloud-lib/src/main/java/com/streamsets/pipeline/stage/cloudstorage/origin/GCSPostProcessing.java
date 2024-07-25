package com.streamsets.pipeline.stage.cloudstorage.origin;

import com.streamsets.pipeline.config.PostProcessingOptions;

public interface GCSPostProcessing {
   PostProcessingOptions getPostProcessingOption();

   GCSArchivingOption getGCSArchivingOption();

   String getPostProcessPrefix();

   String getPostProcessBucket();
}
