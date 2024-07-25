package com.streamsets.pipeline.stage.bigquery.enterprise.destination.definitions;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class TimePartitionTypeChooserValues extends BaseEnumChooserValues {
   public TimePartitionTypeChooserValues() {
      super(TimePartitionType.class);
   }
}
