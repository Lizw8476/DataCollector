package com.streamsets.stage.config.utils;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.stage.config.data.fileformat.QuotingMode;

public class QuotingModeChooserValues extends BaseEnumChooserValues {
   public QuotingModeChooserValues() {
      super(QuotingMode.class);
   }
}
