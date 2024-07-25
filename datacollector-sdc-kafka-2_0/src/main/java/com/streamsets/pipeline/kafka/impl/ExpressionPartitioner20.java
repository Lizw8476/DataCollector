package com.streamsets.pipeline.kafka.impl;

import java.util.Map;
import org.apache.kafka.clients.producer.Partitioner;
import org.apache.kafka.common.Cluster;

public class ExpressionPartitioner20 implements Partitioner {
   public int partition(String topic, Object key, byte[] keyBytes, Object value, byte[] valueBytes, Cluster cluster) {
      return Integer.parseInt((String)key);
   }

   public void close() {
   }

   public void configure(Map map) {
   }
}
