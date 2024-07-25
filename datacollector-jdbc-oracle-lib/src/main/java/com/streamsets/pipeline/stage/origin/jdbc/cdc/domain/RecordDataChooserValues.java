package com.streamsets.pipeline.stage.origin.jdbc.cdc.domain;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class RecordDataChooserValues extends BaseEnumChooserValues {
   public RecordDataChooserValues() {
      super(RecordDataValues.class);
   }
}
