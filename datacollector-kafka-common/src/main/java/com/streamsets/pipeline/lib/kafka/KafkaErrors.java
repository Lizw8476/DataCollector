package com.streamsets.pipeline.lib.kafka;

import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.api.GenerateResourceBundle;

@GenerateResourceBundle
public enum KafkaErrors implements ErrorCode {
   KAFKA_03("Cannot find metadata for topic '{}' from the broker list '{}'"),
   KAFKA_04("Topic '{}' does not exist"),
   KAFKA_05("Topic cannot be empty"),
   KAFKA_06("Zookeeper and broker URIs cannot be empty"),
   KAFKA_07("Invalid broker URI '{}'"),
   KAFKA_09("Invalid Zookeeper connect string '{}' : {}"),
   KAFKA_10("Cannot validate configuration: {}"),
   KAFKA_11("Cannot retrieve metadata for topic '{}' from broker '{}': {}"),
   KAFKA_12("Dynamic Kerberos authentication is only supported in versions >= 0.11"),
   KAFKA_13("Unable to store keytab file in disk: {}"),
   KAFKA_14("Stage Configurations can't be overridden without setting \"Override Stage Configurations\": {}"),
   KAFKA_15("Custom security properties cannot be empty"),
   KAFKA_21("Cannot find a new leader after a Kafka broker failure"),
   KAFKA_22("Error fetching offset data from the broker '{}': {}"),
   KAFKA_23("Cannot find metadata for topic '{}', partition '{}'"),
   KAFKA_24("Cannot find leader for topic '{}', partition '{}'"),
   KAFKA_25("Error communicating with broker '{}' to find leader for topic '{}', partition '{}': {}"),
   KAFKA_26("Error fetching data from Kafka topic '{}', partition '{}', offset '{}"),
   KAFKA_27("Found old offset '{}'. Expected offset '{}'. Discarding message."),
   KAFKA_28("SocketTimeoutException encountered while fetching message from Kafka"),
   KAFKA_29("Error fetching data from Kafka: {}"),
   KAFKA_30("Error fetching offset from Kafka: {}"),
   KAFKA_31("Error connecting to ZooKeeper with connection string '{}': {}"),
   KAFKA_32("Error getting iterator from KafkaStream: {}"),
   KAFKA_33("Define the consumer group"),
   KAFKA_35("Batch wait time cannot be less than 1"),
   KAFKA_37("Cannot parse record from message '{}': {}"),
   KAFKA_40("Messages with XML data cannot have multiple XML documents in a single message"),
   KAFKA_41("Could not get partition count for topic '{}' : {}"),
   KAFKA_42("Could not get partition count for topic '{}'"),
   KAFKA_43("Schema Registry URLs must be configured to use Confluent Deserializer"),
   KAFKA_44("Confluent Avro Deserializer not supported by this version of Kafka."),
   KAFKA_74("Tombstone message: payload is null"),
   KAFKA_78("Batch size greater than maximal batch size allowed in sdc.properties, maxBatchSize: {}"),
   KAFKA_50("Error writing data to the Kafka broker: {}"),
   KAFKA_51("Error serializing record '{}': {}"),
   KAFKA_52("Error evaluating the message key expression '{}' for record '{}': {}"),
   KAFKA_53("Invalid message key expression '{}': {}"),
   KAFKA_54("Error evaluating the partition expression '{}' for record '{}': {}"),
   KAFKA_55("Error converting the partition expression '{}' to a partition ID for topic '{}': {}"),
   KAFKA_56("Partition expression generated an invalid partition ID '{}'. Topic '{}' has {} partitions. Record '{}'."),
   KAFKA_57("Invalid partition expression '{}': {}"),
   KAFKA_58("Field cannot be empty"),
   KAFKA_59("Fields cannot be empty"),
   KAFKA_60("Cannot serialize record '{}'. All records from batch with entity '{}' and offset '{}' for partition '{}' are sent to error: {}"),
   KAFKA_61("Invalid topic expression '{}': {}"),
   KAFKA_62("Topic expression '{}' generated a null or empty topic for record '{}'"),
   KAFKA_63("Error evaluating topic expression '{}' for record '{}': {}"),
   KAFKA_64("Topic White List cannot be empty if topic is resolved at runtime"),
   KAFKA_65("Topic '{}' resolved from record '{}' is not among the allowed topics"),
   KAFKA_66("Kafka Producer configuration '{}' must be specified a valid {} value greater than or equal to 0"),
   KAFKA_67("Error connecting to Kafka Brokers '{}'"),
   KAFKA_68("Error getting metadata for topic '{}' from broker '{}' due to error: {}"),
   KAFKA_69("Message is larger than the maximum allowed size configured in Kafka Broker"),
   KAFKA_70("Include Schema cannot be used in conjunction with Confluent Serializer"),
   KAFKA_71("Schema Registry URLs must be configured to use Confluent Serializer"),
   KAFKA_72("Subject or Schema ID must be defined to use Confluent Serializer"),
   KAFKA_73("Confluent Avro Serializer not supported by this version of Kafka."),
   KAFKA_75("Inherited timestamps from Kafka are enabled but not supported in this Kafka version."),
   KAFKA_76("Auto Offset Reset = 'Timestamp' can only be used for Kafka version >= 0.10.1.0"),
   KAFKA_77("Invalid key serializer '{}' used for the Avro message key format"),
   KAFKA_201("Error handling message key for partition {}, offset {}: {}"),
   KAFKA_202("{} when serializing message key to bytes: {}");

   private final String msg;

   private KafkaErrors(String msg) {
      this.msg = msg;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.msg;
   }

   // $FF: synthetic method
   private static KafkaErrors[] $values() {
      return new KafkaErrors[]{KAFKA_03, KAFKA_04, KAFKA_05, KAFKA_06, KAFKA_07, KAFKA_09, KAFKA_10, KAFKA_11, KAFKA_12, KAFKA_13, KAFKA_14, KAFKA_15, KAFKA_21, KAFKA_22, KAFKA_23, KAFKA_24, KAFKA_25, KAFKA_26, KAFKA_27, KAFKA_28, KAFKA_29, KAFKA_30, KAFKA_31, KAFKA_32, KAFKA_33, KAFKA_35, KAFKA_37, KAFKA_40, KAFKA_41, KAFKA_42, KAFKA_43, KAFKA_44, KAFKA_74, KAFKA_78, KAFKA_50, KAFKA_51, KAFKA_52, KAFKA_53, KAFKA_54, KAFKA_55, KAFKA_56, KAFKA_57, KAFKA_58, KAFKA_59, KAFKA_60, KAFKA_61, KAFKA_62, KAFKA_63, KAFKA_64, KAFKA_65, KAFKA_66, KAFKA_67, KAFKA_68, KAFKA_69, KAFKA_70, KAFKA_71, KAFKA_72, KAFKA_73, KAFKA_75, KAFKA_76, KAFKA_77, KAFKA_201, KAFKA_202};
   }
}
