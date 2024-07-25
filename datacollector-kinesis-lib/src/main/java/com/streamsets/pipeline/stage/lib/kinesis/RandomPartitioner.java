package com.streamsets.pipeline.stage.lib.kinesis;

import org.apache.commons.math3.random.RandomDataGenerator;

public class RandomPartitioner implements Partitioner {
   private RandomDataGenerator random = new RandomDataGenerator();

   public String partition(Object key) {
      return this.random.nextHexString(16);
   }
}
