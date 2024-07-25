package com.streamsets.pipeline.stage.origin.cdc.maprdb;

import java.util.Properties;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.KafkaConsumer;

public class MapRDBCDCKafkaConsumerFactory {
   public Consumer create(Properties props) {
      return new KafkaConsumer(props);
   }
}
