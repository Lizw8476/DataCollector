package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class RecordFormatChooserValues extends BaseEnumChooserValues {
   public RecordFormatChooserValues() {
      super(RecordFormatValues.class);
   }
}
