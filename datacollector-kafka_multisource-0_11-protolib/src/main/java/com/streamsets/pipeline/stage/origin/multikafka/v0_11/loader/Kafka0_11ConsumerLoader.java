package com.streamsets.pipeline.stage.origin.multikafka.v0_11.loader;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.stage.origin.multikafka.MultiSdcKafkaConsumer;
import com.streamsets.pipeline.stage.origin.multikafka.v0_10.loader.Kafka0_10ConsumerLoader;
import java.util.Iterator;
import java.util.Properties;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.header.Header;
import org.apache.kafka.common.header.Headers;

public class Kafka0_11ConsumerLoader extends Kafka0_10ConsumerLoader {
   protected MultiSdcKafkaConsumer createConsumerInternal(Properties properties) {
      return new WrapperKafkaConsumer(new KafkaConsumer(properties));
   }

   protected static class WrapperKafkaConsumer extends Kafka0_10ConsumerLoader.WrapperKafkaConsumer {
      public WrapperKafkaConsumer(Consumer consumer) {
         super(consumer);
      }

      public void addHeaders(Record rec, ConsumerRecord message) {
         Headers headers = message.headers();
         Iterator var4 = headers.iterator();

         while(var4.hasNext()) {
            Header header = (Header)var4.next();
            rec.getHeader().setAttribute(header.key(), new String(header.value()));
         }

      }
   }
}
