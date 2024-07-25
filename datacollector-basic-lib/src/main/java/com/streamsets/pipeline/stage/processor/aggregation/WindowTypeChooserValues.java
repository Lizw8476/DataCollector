package com.streamsets.pipeline.stage.processor.aggregation;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class WindowTypeChooserValues extends BaseEnumChooserValues {
   public WindowTypeChooserValues() {
      super(WindowType.class);
   }
}
