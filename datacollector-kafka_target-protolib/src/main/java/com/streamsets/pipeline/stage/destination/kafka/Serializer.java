package com.streamsets.pipeline.stage.destination.kafka;

import com.streamsets.pipeline.api.Label;

public enum Serializer implements Label {
   STRING("String", "org.apache.kafka.common.serialization.StringSerializer", "org.apache.kafka.common.serialization.StringSerializer"),
   DEFAULT("Default", "org.apache.kafka.common.serialization.ByteArraySerializer", "org.apache.kafka.common.serialization.ByteArraySerializer"),
   CONFLUENT("Confluent", "io.confluent.kafka.serializers.KafkaAvroSerializer", "org.apache.kafka.common.serialization.ByteArraySerializer");

   private final String label;
   private final String keyClass;
   private final String valueClass;

   private Serializer(String label, String keyClass, String valueClass) {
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
   private static Serializer[] $values() {
      return new Serializer[]{STRING, DEFAULT, CONFLUENT};
   }

   class SerializerConstants {
      static final String STRING_SERIALIZER = "org.apache.kafka.common.serialization.StringSerializer";
      static final String BYTE_ARRAY_SERIALIZER = "org.apache.kafka.common.serialization.ByteArraySerializer";
      static final String KAFKA_AVRO_SERIALIZER = "io.confluent.kafka.serializers.KafkaAvroSerializer";

      private SerializerConstants() {
      }
   }
}
