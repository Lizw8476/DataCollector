package com.streamsets.pipeline.stage.lib.kinesis;

public class ExpressionPartitioner implements Partitioner {
   public String partition(Object key) {
      return String.valueOf(key);
   }
}
