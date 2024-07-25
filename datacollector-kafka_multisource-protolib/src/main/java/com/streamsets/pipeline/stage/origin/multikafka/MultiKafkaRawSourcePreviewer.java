package com.streamsets.pipeline.stage.origin.multikafka;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.RawSourcePreviewer;
import com.streamsets.pipeline.api.ConfigDef.Type;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Collection;
import java.util.Iterator;
import java.util.Properties;
import java.util.stream.Collectors;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;

public class MultiKafkaRawSourcePreviewer implements RawSourcePreviewer {
   private final String MULTI_KAFKA_GROUP_NAME = "multiKafkaRawPreview";
   private final String KAFKA_STRING_DESERIALIZER = "org.apache.kafka.common.serialization.StringDeserializer";
   private String mimeType;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "localhost",
      label = "Broker Host",
      description = "",
      displayPosition = 10
   )
   public String brokerHost;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "9092",
      label = "Broker Port",
      description = "",
      displayPosition = 20,
      min = 1L,
      max = 2147483647L
   )
   public int brokerPort;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      defaultValue = "myTopic",
      label = "Topic",
      description = "Specify topic name, or leave blank to retrieve list of topics",
      displayPosition = 30
   )
   public String topic;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "1000",
      label = "Max Wait Time (millisecs)",
      description = "Max time to wait for data from Kafka",
      displayPosition = 50,
      min = 1L,
      max = 2147483647L
   )
   public int pollTimeout;

   public InputStream preview(int maxLength) {
      Properties props = new Properties();
      props.put("bootstrap.servers", this.brokerHost + ":" + this.brokerPort);
      props.put("group.id", "multiKafkaRawPreview");
      props.put("enable.auto.commit", "false");
      props.put("auto.offset.reset", "earliest");
      props.put("key.deserializer", "org.apache.kafka.common.serialization.StringDeserializer");
      props.put("value.deserializer", "org.apache.kafka.common.serialization.StringDeserializer");

      ByteArrayOutputStream baos;
      try {
         Consumer consumer = new KafkaConsumer(props);

         try {
            baos = new ByteArrayOutputStream(maxLength);
            if (this.topic.isEmpty()) {
               baos.write(this.convertToRawListString(consumer.listTopics().keySet()).getBytes());
            } else {
               consumer.subscribe(Arrays.asList(this.topic));
               ConsumerRecords records = consumer.poll((long)this.pollTimeout);
               if (records.isEmpty()) {
                  baos.write("<no messages>".getBytes());
               } else {
                  Iterator var6 = records.iterator();

                  while(var6.hasNext()) {
                     ConsumerRecord record = (ConsumerRecord)var6.next();
                     baos.write(((String)record.value()).getBytes());
                  }
               }
            }

            baos.flush();
            baos.close();
         } catch (Throwable var9) {
            try {
               consumer.close();
            } catch (Throwable var8) {
               var9.addSuppressed(var8);
            }

            throw var9;
         }

         consumer.close();
      } catch (Exception var10) {
         throw new RuntimeException(var10);
      }

      return new ByteArrayInputStream(baos.toByteArray());
   }

   private String convertToRawListString(Collection collection) {
      return "[ " + (String)collection.stream().map((x) -> {
         return '"' + x.toString() + '"';
      }).collect(Collectors.joining(", ")) + " ]";
   }

   public String getMimeType() {
      return this.mimeType;
   }

   public void setMimeType(String mimeType) {
      this.mimeType = mimeType;
   }
}
