package com.streamsets.pipeline.stage.destination.influxdb;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import org.influxdb.InfluxDB;

public class ConsistencyLevelChooserValues extends BaseEnumChooserValues {
   public ConsistencyLevelChooserValues() {
      super(InfluxDB.ConsistencyLevel.class);
   }
}
