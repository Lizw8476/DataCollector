package com.streamsets.pipeline.stage.destination.influxdb;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class RecordConverterChooserValues extends BaseEnumChooserValues {
   public RecordConverterChooserValues() {
      super(RecordConverterType.class);
   }
}
