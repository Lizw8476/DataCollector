package com.streamsets.pipeline.stage.destination.influxdb2;

import com.influxdb.client.domain.WritePrecision;
import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class WritePrecisionChooserValues extends BaseEnumChooserValues {
   public WritePrecisionChooserValues() {
      super(WritePrecision.class);
   }
}
