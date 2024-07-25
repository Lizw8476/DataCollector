package com.streamsets.pipeline.stage.destination.maprstreams;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.kafka.api.PartitionStrategy;

public class PartitionStrategyChooserValues extends BaseEnumChooserValues {
   public PartitionStrategyChooserValues() {
      super(PartitionStrategy.class);
   }
}
