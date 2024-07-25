package com.streamsets.pipeline.stage.webclient.common.domain;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class TimeoutTypeValuesChooser extends BaseEnumChooserValues {
   public TimeoutTypeValuesChooser() {
      super(TimeoutTypeValues.eligible());
   }
}
