package com.streamsets.pipeline.stage.cloudstorage.origin;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.config.PostProcessingOptions;

public class GCSPostProcessingChooserValues extends BaseEnumChooserValues {
   public GCSPostProcessingChooserValues() {
      super(PostProcessingOptions.class);
   }
}
