package com.streamsets.pipeline.stage.processor.aggregation;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class WindowLengthChooserValues extends BaseEnumChooserValues {
   public WindowLengthChooserValues() {
      super(new TimeWindow[]{TimeWindow.TW_1M, TimeWindow.TW_5M, TimeWindow.TW_10M, TimeWindow.TW_30M, TimeWindow.TW_1H, TimeWindow.TW_6H, TimeWindow.TW_12H, TimeWindow.TW_1D});
   }
}
