package com.streamsets.pipeline.stage.origin.kafka;

import com.streamsets.pipeline.api.Label;

public enum Deserializer implements Label {
   STRING("String", "org.apache.kafka.common.serialization.StringDeserializer", "org.apache.kafka.common.serialization.StringDeserializer"),
   DEFAULT("Default", "org.apache.kafka.common.serialization.ByteArrayDeserializer", "org.apache.kafka.common.serialization.ByteArrayDeserializer"),
   CONFLUENT("Confluent", "io.confluent.kafka.serializers.KafkaAvroDeserializer", "org.apache.kafka.common.serialization.ByteArrayDeserializer");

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
      return new Deserializer[]{STRING, DEFAULT, CONFLUENT};
   }

   class SerializerConstants {
      static final String STRING_DESERIALIZER = "org.apache.kafka.common.serialization.StringDeserializer";
      static final String BYTE_ARRAY_DESERIALIZER = "org.apache.kafka.common.serialization.ByteArrayDeserializer";
      static final String KAFKA_AVRO_DESERIALIZER = "io.confluent.kafka.serializers.KafkaAvroDeserializer";

      private SerializerConstants() {
      }
   }
}
