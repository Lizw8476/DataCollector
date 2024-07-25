package com.streamsets.pipeline.spark;

import java.util.Map;
import org.apache.spark.rdd.RDD;

public interface KafkaOffsetManager {
   void saveOffsets(RDD var1);

   Map getOffsetForDStream(String var1, int var2);
}
