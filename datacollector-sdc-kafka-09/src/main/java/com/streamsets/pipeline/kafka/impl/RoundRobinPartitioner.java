package com.streamsets.pipeline.kafka.impl;

import java.util.Map;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.kafka.clients.producer.Partitioner;
import org.apache.kafka.common.Cluster;

public class RoundRobinPartitioner implements Partitioner {
   private final AtomicInteger counter = new AtomicInteger((new Random()).nextInt(Integer.MAX_VALUE));

   public int partition(String topic, Object key, byte[] keyBytes, Object value, byte[] valueBytes, Cluster cluster) {
      int availablePartitions = cluster.partitionCountForTopic(topic);
      int partition = this.counter.getAndIncrement() % availablePartitions;
      if (this.counter.get() == Integer.MAX_VALUE) {
         this.counter.set(0);
      }

      return partition;
   }

   public void close() {
   }

   public void configure(Map map) {
   }
}
