package com.streamsets.pipeline.kafka.impl;

import java.util.Map;
import java.util.Random;
import org.apache.kafka.clients.producer.StreamsPartitioner;

public class Mapr61RandomPartitioner implements StreamsPartitioner {
   private final Random random = new Random();

   public int partition(String topic, Object key, byte[] keyBytes, Object value, byte[] valueBytes, int numPartitions) {
      return this.random.nextInt(numPartitions);
   }

   public void close() {
   }

   public void configure(Map map) {
   }
}
