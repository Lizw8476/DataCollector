package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class StartModeChooserValues extends BaseEnumChooserValues {
   public StartModeChooserValues() {
      super(StartModeValues.class);
   }
}
