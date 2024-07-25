package com.streamsets.pipeline;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.config.ZonedDateTimeFormat;

public class ZonedDateTimeFormatChooserValues extends BaseEnumChooserValues {
   public ZonedDateTimeFormatChooserValues() {
      super(ZonedDateTimeFormat.class);
   }
}
