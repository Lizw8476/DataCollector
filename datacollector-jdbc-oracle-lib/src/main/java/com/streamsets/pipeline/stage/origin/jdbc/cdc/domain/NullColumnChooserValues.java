package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class NullColumnChooserValues extends BaseEnumChooserValues {
   public NullColumnChooserValues() {
      super(NullColumnValues.class);
   }
}
