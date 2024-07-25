package com.streamsets.pipeline.stage.destination.pulsar;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class PulsarPartitionTypeChooserValues extends BaseEnumChooserValues {
   public PulsarPartitionTypeChooserValues() {
      super(PulsarPartitionType.values());
   }
}
