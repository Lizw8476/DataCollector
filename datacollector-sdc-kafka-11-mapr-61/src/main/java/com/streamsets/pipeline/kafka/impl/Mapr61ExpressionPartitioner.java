package com.streamsets.pipeline.kafka.impl;

import java.util.Map;
import org.apache.kafka.clients.producer.StreamsPartitioner;

public class Mapr61ExpressionPartitioner implements StreamsPartitioner {
   public int partition(String topic, Object key, byte[] keyBytes, Object value, byte[] valueBytes, int numPartitions) {
      return Integer.parseInt((String)key);
   }

   public void close() {
   }

   public void configure(Map map) {
   }
}
