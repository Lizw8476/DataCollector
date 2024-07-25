package com.streamsets.pipeline.spark;

import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.kafka.common.TopicPartition;
import org.apache.spark.rdd.RDD;
import org.apache.spark.streaming.kafka09.HasOffsetRanges;
import org.apache.spark.streaming.kafka09.OffsetRange;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class MaprStreamsOffsetManagerImpl implements KafkaOffsetManager {
   private static final Logger LOG = LoggerFactory.getLogger(MaprStreamsOffsetManagerImpl.class);
   private static final MaprStreamsOffsetManagerImpl INSTANCE = new MaprStreamsOffsetManagerImpl();

   private MaprStreamsOffsetManagerImpl() {
   }

   public static MaprStreamsOffsetManagerImpl get() {
      return INSTANCE;
   }

   private static Map getOffsetToSave(OffsetRange[] offsetRanges) {
      Map partitionToOffset = new LinkedHashMap();

      for(int i = 0; i < offsetRanges.length; ++i) {
         partitionToOffset.put(offsetRanges[i].partition(), offsetRanges[i].untilOffset());
         LOG.info("Offset Range From RDD - Partition:{}, From Offset:{}, Until Offset:{}", new Object[]{offsetRanges[i].partition(), offsetRanges[i].fromOffset(), offsetRanges[i].untilOffset()});
      }

      return partitionToOffset;
   }

   public void saveOffsets(RDD rdd) {
      Map offset = getOffsetToSave(((HasOffsetRanges)rdd).offsetRanges());
      if (!offset.isEmpty()) {
         SparkStreamingBinding.offsetHelper.saveOffsets(offset);
      } else {
         LOG.trace("Offset is empty");
      }

   }

   private Map readOffsets(int numberOfPartitions) {
      return MapRStreaming22Binding.offsetHelper.readOffsets(numberOfPartitions);
   }

   public Map getOffsetForDStream(String topic, int numberOfPartitions) {
      Map offsetForDStream = new HashMap();
      Map partitionsToOffset = this.readOffsets(numberOfPartitions);
      Iterator var5 = partitionsToOffset.entrySet().iterator();

      while(var5.hasNext()) {
         Map.Entry partitionAndOffset = (Map.Entry)var5.next();
         offsetForDStream.put(new TopicPartition(topic, (Integer)partitionAndOffset.getKey()), (Long)partitionAndOffset.getValue());
      }

      return offsetForDStream;
   }
}
