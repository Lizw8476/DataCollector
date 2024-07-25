package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class TruncateHandlingChooserValues extends BaseEnumChooserValues {
   public TruncateHandlingChooserValues() {
      super(TruncateHandlingValues.class);
   }
}
