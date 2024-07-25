package com.streamsets.pipeline.kafka.impl;

import java.util.List;
import java.util.Map;
import java.util.Random;
import org.apache.kafka.clients.producer.Partitioner;
import org.apache.kafka.common.Cluster;

public class RandomPartitioner implements Partitioner {
   private final Random random = new Random();

   public int partition(String topic, Object key, byte[] keyBytes, Object value, byte[] valueBytes, Cluster cluster) {
      List partitionInfos = cluster.partitionsForTopic(topic);
      int availablePartitions = partitionInfos.size();
      return this.random.nextInt(availablePartitions);
   }

   public void close() {
   }

   public void configure(Map map) {
   }
}
