package com.streamsets.pipeline.stage.webclient.common.description.contract;

import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.stage.destination.lib.DataGeneratorFormatConfig;

public interface WebClientRequestDataConfiguration {
   DataFormat dataFormat();

   DataGeneratorFormatConfig dataFormatConfiguration();
}
