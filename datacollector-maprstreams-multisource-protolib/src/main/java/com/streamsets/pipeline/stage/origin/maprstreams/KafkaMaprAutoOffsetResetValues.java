package com.streamsets.pipeline.stage.origin.maprstreams;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class KafkaMaprAutoOffsetResetValues extends BaseEnumChooserValues {
   public KafkaMaprAutoOffsetResetValues() {
      super(KafkaMaprAutoOffsetReset.values());
   }
}
