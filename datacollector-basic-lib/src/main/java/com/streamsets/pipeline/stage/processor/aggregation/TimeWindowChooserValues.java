package com.streamsets.pipeline.stage.processor.aggregation;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class TimeWindowChooserValues extends BaseEnumChooserValues {
   public TimeWindowChooserValues() {
      super(TimeWindow.class);
   }
}
