package com.streamsets.pipeline.lib.kafka;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class KafkaAutoOffsetResetValues extends BaseEnumChooserValues {
   public KafkaAutoOffsetResetValues() {
      super(KafkaAutoOffsetReset.values());
   }
}
