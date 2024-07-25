package com.streamsets.pipeline.stage.origin.kafka;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.RawSourcePreviewer;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.kafka.api.LowLevelConsumerFactorySettings;
import com.streamsets.pipeline.kafka.api.MessageAndOffset;
import com.streamsets.pipeline.kafka.api.SdcKafkaLowLevelConsumer;
import com.streamsets.pipeline.kafka.api.SdcKafkaLowLevelConsumerFactory;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Iterator;
import java.util.List;

public class KafkaRawSourcePreviewer implements RawSourcePreviewer {
   private static final String CLIENT_PREFIX = "StreamSetsKafkaPreviewer";
   private static final String DOT = ".";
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
      required = true,
      type = Type.STRING,
      defaultValue = "myTopic",
      label = "Topic",
      description = "",
      displayPosition = 30
   )
   public String topic;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "0",
      label = "Partition",
      description = "",
      displayPosition = 40,
      min = 0L,
      max = 2147483647L
   )
   public int partition;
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
   public int maxWaitTime;

   public InputStream preview(int maxLength) {
      LowLevelConsumerFactorySettings lowLevelConsumerFactorySettings = new LowLevelConsumerFactorySettings(this.topic, this.partition, this.brokerHost, this.brokerPort, "StreamSetsKafkaPreviewer." + this.topic + "." + this.partition, 0, maxLength, this.maxWaitTime);
      SdcKafkaLowLevelConsumer kafkaConsumer = SdcKafkaLowLevelConsumerFactory.create(lowLevelConsumerFactorySettings).create();

      try {
         kafkaConsumer.init();
         List messages = kafkaConsumer.read(kafkaConsumer.getOffsetToRead(true));
         ByteArrayOutputStream bOut = new ByteArrayOutputStream(maxLength);
         Iterator var6 = messages.iterator();

         while(var6.hasNext()) {
            MessageAndOffset m = (MessageAndOffset)var6.next();
            bOut.write((byte[])m.getPayload());
         }

         bOut.flush();
         bOut.close();
         return new ByteArrayInputStream(bOut.toByteArray());
      } catch (Exception var8) {
         throw new RuntimeException(var8);
      }
   }

   public String getMimeType() {
      return this.mimeType;
   }

   public void setMimeType(String mimeType) {
      this.mimeType = mimeType;
   }
}
