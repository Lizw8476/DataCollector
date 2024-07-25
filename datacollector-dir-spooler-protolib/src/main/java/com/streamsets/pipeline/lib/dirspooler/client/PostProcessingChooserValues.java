package com.streamsets.pipeline.lib.dirspooler.client;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.config.PostProcessingOptions;

public class PostProcessingChooserValues extends BaseEnumChooserValues {
   public PostProcessingChooserValues() {
      super(PostProcessingOptions.class);
   }
}
