package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class UnsupportedColumnChooserValues extends BaseEnumChooserValues {
   public UnsupportedColumnChooserValues() {
      super(UnsupportedColumnValues.class);
   }
}
