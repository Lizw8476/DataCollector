package com.streamsets.pipeline.stage.destination.kinesis;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class PartitionStrategyChooserValues extends BaseEnumChooserValues {
   public PartitionStrategyChooserValues() {
      super(new Enum[]{PartitionStrategy.EXPRESSION, PartitionStrategy.RANDOM});
   }
}
