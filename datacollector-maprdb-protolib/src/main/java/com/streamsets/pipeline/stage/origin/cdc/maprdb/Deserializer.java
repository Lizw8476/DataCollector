package com.streamsets.pipeline.stage.origin.cdc.maprdb;

import com.streamsets.pipeline.api.Label;

public enum Deserializer implements Label {
   STRING("String", "org.apache.kafka.common.serialization.StringDeserializer", "org.apache.kafka.common.serialization.StringDeserializer"),
   BYTEARRAY("Default", "org.apache.kafka.common.serialization.ByteArrayDeserializer", "org.apache.kafka.common.serialization.ByteArrayDeserializer"),
   CHANGEDATARECORD("Change Data Record", "com.mapr.db.cdc.ChangeDataRecordDeserializer", "com.mapr.db.cdc.ChangeDataRecordDeserializer");

   private final String label;
   private final String keyClass;
   private final String valueClass;

   private Deserializer(String label, String keyClass, String valueClass) {
      this.label = label;
      this.keyClass = keyClass;
      this.valueClass = valueClass;
   }

   public String getLabel() {
      return this.label;
   }

   public String getKeyClass() {
      return this.keyClass;
   }

   public String getValueClass() {
      return this.valueClass;
   }

   // $FF: synthetic method
   private static Deserializer[] $values() {
      return new Deserializer[]{STRING, BYTEARRAY, CHANGEDATARECORD};
   }
}
