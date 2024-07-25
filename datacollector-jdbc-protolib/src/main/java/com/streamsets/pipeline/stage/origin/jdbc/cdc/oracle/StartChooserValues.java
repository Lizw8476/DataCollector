package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class StartChooserValues extends BaseEnumChooserValues {
   public StartChooserValues() {
      super(StartValues.class);
   }
}
