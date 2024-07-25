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
import org.apache.spark.streaming.kafka010.ConsumerStrategies;
import org.apache.spark.streaming.kafka010.KafkaUtils;
import org.apache.spark.streaming.kafka010.LocationStrategies;

public class Kafka010SparkStreamingBinding extends SparkStreamingBinding {
   public Kafka010SparkStreamingBinding(Properties properties) {
      super(properties);
   }

   public JavaStreamingContextFactory getStreamingContextFactory(SparkConf conf, String topic, String groupId, String autoOffsetValue, boolean shouldOutputLogsToStdout) {
      return new JavaStreamingContextFactoryImplKafka010(conf, Utils.getKafkaMaxWaitTime(this.getProperties()), Utils.getKafkaMetadataBrokerList(this.getProperties()), topic, Utils.getNumberOfPartitions(this.getProperties()), groupId, Utils.getKafkaAutoOffsetValue(this.getProperties()), shouldOutputLogsToStdout, Utils.getKafkaPartitionRateLimit(this.getProperties()), Utils.getExtraKafkaConfigs(this.getProperties()));
   }

   protected class JavaStreamingContextFactoryImplKafka010 extends SparkStreamingBinding.JavaStreamingContextFactoryImpl {
      JavaStreamingContextFactoryImplKafka010(SparkConf sparkConf, long duration, String metaDataBrokerList, String topic, int numberOfPartitions, String groupId, String autoOffsetValue, boolean shouldOutputLogsToStdout, int maxRatePerPartition, Map extraKafkaConfigs) {
         super(Kafka010SparkStreamingBinding.this, sparkConf, duration, metaDataBrokerList, topic, numberOfPartitions, groupId, autoOffsetValue, shouldOutputLogsToStdout, maxRatePerPartition, extraKafkaConfigs);
      }

      public JavaStreamingContext createDStream(JavaStreamingContext result, Map props) {
         props.put("bootstrap.servers", this.metaDataBrokerList);
         props.put("auto.offset.reset", this.autoOffsetValue);
         props.putAll(this.extraKafkaConfigs);
         List topics = ImmutableList.of(this.topic);
         JavaInputDStream stream;
         if (SparkStreamingBinding.offsetHelper.isSDCCheckPointing()) {
            Map fromOffsets = KafkaOffsetManagerImpl.get().getOffsetForDStream(this.topic, this.numberOfPartitions);
            stream = KafkaUtils.createDirectStream(result, LocationStrategies.PreferConsistent(), ConsumerStrategies.Assign(new ArrayList(fromOffsets.keySet()), props, fromOffsets));
         } else {
            stream = KafkaUtils.createDirectStream(result, LocationStrategies.PreferConsistent(), ConsumerStrategies.Subscribe(topics, props));
         }

         .MODULE$.foreach(stream.dstream(), KafkaOffsetManagerImpl.get());
         return result;
      }
   }
}
