package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class StartChooserValues extends BaseEnumChooserValues {
   public StartChooserValues() {
      super(StartValues.class);
   }
}
