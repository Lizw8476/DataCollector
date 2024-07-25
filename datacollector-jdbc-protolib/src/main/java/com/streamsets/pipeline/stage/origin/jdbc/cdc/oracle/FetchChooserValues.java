package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class FetchChooserValues extends BaseEnumChooserValues {
   public FetchChooserValues() {
      super(FetchValues.class);
   }
}
