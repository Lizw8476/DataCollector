package com.streamsets.pipeline.stage.destination.kafka;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;
import com.streamsets.pipeline.kafka.api.ProducerKeyFormat;

public class ProducerKeyFormatChooserValues extends BaseEnumChooserValues {
   public ProducerKeyFormatChooserValues() {
      super(ProducerKeyFormat.class);
   }
}
