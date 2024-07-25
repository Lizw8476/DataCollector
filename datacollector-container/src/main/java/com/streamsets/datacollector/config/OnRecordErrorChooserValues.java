package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.OnRecordError;
import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class OnRecordErrorChooserValues extends BaseEnumChooserValues {
   public OnRecordErrorChooserValues() {
      super(OnRecordError.class);
   }
}
