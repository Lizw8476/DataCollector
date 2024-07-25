package com.streamsets.pipeline.stage.destination.influxdb;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import java.util.concurrent.TimeUnit;

public class TimeUnitChooserValues extends BaseEnumChooserValues {
   public TimeUnitChooserValues() {
      super(TimeUnit.class);
   }
}
