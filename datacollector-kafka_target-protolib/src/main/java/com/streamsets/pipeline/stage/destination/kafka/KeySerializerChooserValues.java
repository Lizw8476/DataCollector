package com.streamsets.pipeline.stage.destination.kafka;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class KeySerializerChooserValues extends BaseEnumChooserValues {
   public KeySerializerChooserValues() {
      super(new Serializer[]{Serializer.STRING, Serializer.CONFLUENT});
   }
}
