package com.streamsets.pipeline.lib.dirspooler.client;

import com.streamsets.pipeline.lib.dirspooler.client.accessor.ClientAccessor;

public interface SpoolerConfigs {
   String getProvider();

   String getLocation();

   int getNumberOfThreads();

   int getPoolSize();

   ObjectOrdering getObjectOrdering();

   String getDelimiter();

   String getCommonPrefix();

   String getPrefixPattern();

   ClientAccessor createClientAccessor();

   PostProcessingConfigs getPostProcessingConfig();

   ErrorProcessingConfigs getErrorConfigs();
}
