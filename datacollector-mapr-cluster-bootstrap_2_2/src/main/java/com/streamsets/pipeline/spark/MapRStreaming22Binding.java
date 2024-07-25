package com.streamsets.pipeline.spark;

import com.google.common.collect.ImmutableList;
import com.streamsets.pipeline.Utils;
import com.streamsets.pipeline.spark.Driver.;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import org.apache.spark.SparkConf;
import org.apache.spark.streaming.api.java.JavaInputDStream;
import org.apache.spark.streaming.api.java.JavaStreamingContext;
import org.apache.spark.streaming.kafka09.ConsumerStrategies;
import org.apache.spark.streaming.kafka09.KafkaUtils;
import org.apache.spark.streaming.kafka09.LocationStrategies;

public class MapRStreaming22Binding extends SparkStreamingBinding {
   public MapRStreaming22Binding(Properties properties) {
      super(properties);
   }

   public String getTopic() {
      return Utils.getMaprStreamsTopic(this.getProperties());
   }

   protected String getConsumerGroup() {
      return Utils.getMaprStreamsConsumerGroup(this.getProperties());
   }

   public JavaStreamingContextFactory getStreamingContextFactory(SparkConf conf, String topic, String groupId, String autoOffsetValue, boolean shouldOutputLogsToStdout) {
      return new MapRJavaStreamingContextFactoryImpl(conf, Utils.getMaprStreamsWaitTime(this.getProperties()), topic, Utils.getNumberOfPartitions(this.getProperties()), Utils.getPropertyOrEmptyString(this.getProperties(), "auto.offset.reset"), groupId, shouldOutputLogsToStdout, Utils.getMaprStreamsRateLimit(this.getProperties()), Utils.getExtraKafkaConfigs(this.getProperties()));
   }

   public class MapRJavaStreamingContextFactoryImpl extends SparkStreamingBinding.JavaStreamingContextFactoryImpl {
      public MapRJavaStreamingContextFactoryImpl(SparkConf sparkConf, long duration, String topic, int numberOfPartitions, String autoOffsetValue, String groupId, boolean shouldOutputLogsToStdout, int maxRatePerPartition, Map extraKafkaConfigs) {
         super(MapRStreaming22Binding.this, sparkConf, duration, null, topic, numberOfPartitions, groupId, autoOffsetValue, shouldOutputLogsToStdout, maxRatePerPartition, extraKafkaConfigs);
      }

      public JavaStreamingContext createDStream(JavaStreamingContext result, Map props) {
         List topics = ImmutableList.of(this.topic);
         if (!this.autoOffsetValue.isEmpty()) {
            props.put("auto.offset.reset", this.autoOffsetValue);
         }

         props.putAll(this.extraKafkaConfigs);
         JavaInputDStream stream;
         if (SparkStreamingBinding.offsetHelper.isSDCCheckPointing()) {
            Map fromOffsets = MaprStreamsOffsetManagerImpl.get().getOffsetForDStream(this.topic, this.numberOfPartitions);
            stream = KafkaUtils.createDirectStream(result, LocationStrategies.PreferConsistent(), ConsumerStrategies.Assign(new ArrayList(fromOffsets.keySet()), props, fromOffsets));
         } else {
            stream = KafkaUtils.createDirectStream(result, LocationStrategies.PreferConsistent(), ConsumerStrategies.Subscribe(topics, props));
         }

         .MODULE$.foreach(stream.dstream(), MaprStreamsOffsetManagerImpl.get());
         return result;
      }
   }
}
