package com.streamsets.pipeline.stage.origin.kafka;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class ValueDeserializerChooserValues extends BaseEnumChooserValues {
   public ValueDeserializerChooserValues() {
      super(new Deserializer[]{Deserializer.DEFAULT, Deserializer.CONFLUENT});
   }
}
