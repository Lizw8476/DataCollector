package com.streamsets.pipeline.lib.dirspooler.client;

import com.streamsets.pipeline.config.PostProcessingOptions;

public interface PostProcessingConfigs {
   PostProcessingOptions getPostProcessingOption();

   ArchivingOption getArchivingOption();

   String getNewLocation();

   String getNewPrefix();
}
