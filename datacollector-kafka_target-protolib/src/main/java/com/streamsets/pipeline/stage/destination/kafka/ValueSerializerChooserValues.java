package com.streamsets.pipeline.stage.destination.kafka;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class ValueSerializerChooserValues extends BaseEnumChooserValues {
   public ValueSerializerChooserValues() {
      super(new Serializer[]{Serializer.DEFAULT, Serializer.CONFLUENT});
   }
}
