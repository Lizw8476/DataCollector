package com.streamsets.pipeline.stage.origin.multikafka;

import com.streamsets.pipeline.api.base.BaseEnumChooserValues;

public class KeyDeserializerChooserValues extends BaseEnumChooserValues {
   public KeyDeserializerChooserValues() {
      super(new Deserializer[]{Deserializer.STRING, Deserializer.CONFLUENT});
   }
}
