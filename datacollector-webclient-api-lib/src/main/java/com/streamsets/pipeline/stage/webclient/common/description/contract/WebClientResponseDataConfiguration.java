package com.streamsets.pipeline.stage.webclient.common.description.contract;

import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;
import com.streamsets.pipeline.stage.webclient.common.domain.HttpCollectModeValues;

public interface WebClientResponseDataConfiguration {
   HttpCollectModeValues collectMode();

   DataFormat dataFormat();

   DataParserFormatConfig dataFormatConfiguration();
}
