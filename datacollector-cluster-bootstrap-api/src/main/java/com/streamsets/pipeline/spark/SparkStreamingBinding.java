package com.streamsets.pipeline.spark;

import com.streamsets.pipeline.ClusterBinding;
import com.streamsets.pipeline.SdcClusterOffsetHelper;
import com.streamsets.pipeline.Utils;
import java.io.IOException;
import java.net.URI;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Properties;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.spark.SparkConf;
import org.apache.spark.api.java.JavaSparkContext;
import org.apache.spark.sql.SparkSession;
import org.apache.spark.streaming.Duration;
import org.apache.spark.streaming.api.java.JavaStreamingContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class SparkStreamingBinding implements ClusterBinding {
   static final String AUTO_OFFSET_RESET = "auto.offset.reset";
   static final String CHECKPOINT_BASE_DIR = ".streamsets-spark-streaming";
   private static final String RDD_CHECKPOINT_DIR = "rdd-checkpoints";
   static final String SDC_ID = "sdc.id";
   private static final Logger LOG = LoggerFactory.getLogger(SparkStreamingBinding.class);
   private JavaStreamingContext ssc;
   private final Properties properties;
   private FileSystem hdfs;
   private SparkSession sparkSession;
   public static SdcClusterOffsetHelper offsetHelper;
   private static final String KAFKA_AUTO_RESET_EARLIEST = "earliest";
   private static final String KAFKA_AUTO_RESET_LATEST = "latest";
   private static final String KAFKA_AUTO_RESET_SMALLEST = "smallest";
   private static final String KAFKA_AUTO_RESET_LARGEST = "largest";
   private static final Map KAFKA_POST_0_9_TO_PRE_0_9_CONFIG_CHANGES = new HashMap();

   public SparkStreamingBinding(Properties properties) {
      this.properties = (Properties)Utils.checkNotNull(properties, "Properties");
   }

   public void init() throws Exception {
      Iterator var1 = this.properties.keySet().iterator();

      while(var1.hasNext()) {
         Object key = var1.next();
         logMessage("Property => " + key + " => " + this.properties.getProperty(key.toString()), false);
      }

      SparkConf conf = (new SparkConf()).setAppName("StreamSets Data Collector: " + this.properties.getProperty("cluster.pipeline.title"));
      conf.set("spark.serializer", "org.apache.spark.serializer.KryoSerializer");
      String topic = this.getTopic();
      String consumerGroup = this.getConsumerGroup();
      Configuration hadoopConf = new Configuration();
      URI hdfsURI = FileSystem.getDefaultUri(hadoopConf);
      logMessage("Default FS URI: " + hdfsURI, false);
      this.hdfs = (new Path(hdfsURI)).getFileSystem(hadoopConf);
      Path checkPointPath = new Path(this.hdfs.getHomeDirectory(), this.getCheckPointPath(topic, consumerGroup).getPath());
      this.hdfs.mkdirs(checkPointPath);
      if (!this.hdfs.isDirectory(checkPointPath)) {
         throw new IllegalStateException("Could not create checkpoint path: " + checkPointPath);
      } else {
         offsetHelper = new SdcClusterOffsetHelper(checkPointPath, this.hdfs, Utils.getKafkaMaxWaitTime(this.properties));
         JavaStreamingContextFactory javaStreamingContextFactory = this.getStreamingContextFactory(conf, topic, consumerGroup, Utils.getPropertyOrEmptyString(this.properties, "auto.offset.reset"), false);
         this.ssc = javaStreamingContextFactory.create();
         this.sparkSession = javaStreamingContextFactory.getSparkSession();
         Path rddCheckpointDir = new Path(checkPointPath, "rdd-checkpoints");
         if (this.hdfs.exists(rddCheckpointDir)) {
            this.hdfs.delete(rddCheckpointDir, true);
         }

         this.hdfs.mkdirs(rddCheckpointDir);
         this.ssc.checkpoint(rddCheckpointDir.toString());
         Thread shutdownHookThread = new Thread("Spark.shutdownHook") {
            public void run() {
               SparkStreamingBinding.LOG.debug("Gracefully stopping Spark Streaming Application");
               SparkStreamingBinding.this.ssc.stop(true, true);
               SparkStreamingBinding.LOG.info("Application stopped");
            }
         };
         Runtime.getRuntime().addShutdownHook(shutdownHookThread);
         logMessage("Making calls through spark context ", false);
      }
   }

   protected Properties getProperties() {
      return this.properties;
   }

   protected String getTopic() {
      return Utils.getKafkaTopic(this.getProperties());
   }

   protected String getConsumerGroup() {
      return Utils.getKafkaConsumerGroup(this.getProperties());
   }

   CheckpointPath getCheckPointPath(String topic, String consumerGroup) {
      return (new CheckpointPath.Builder(".streamsets-spark-streaming")).sdcId(Utils.getPropertyNotNull(this.properties, "sdc.id")).topic(topic).consumerGroup(consumerGroup).pipelineName(Utils.getPropertyNotNull(this.properties, "cluster.pipeline.name")).build();
   }

   public JavaStreamingContext getStreamingContext() {
      return this.ssc;
   }

   public void startContext() {
      this.ssc.start();
   }

   public void awaitTermination() throws Exception {
      this.ssc.awaitTermination();
   }

   public void close() {
      if (this.ssc != null) {
         this.ssc.close();
      }

      if (this.hdfs != null) {
         try {
            this.hdfs.close();
         } catch (IOException var2) {
            LOG.error("Failed to close FileSystem. Reason: {}", var2.toString(), var2);
         }
      }

   }

   static void logMessage(String message, boolean shouldPrintToStdOut) {
      if (shouldPrintToStdOut) {
         System.out.println(message);
      } else {
         LOG.info(message);
      }

   }

   public abstract JavaStreamingContextFactory getStreamingContextFactory(SparkConf var1, String var2, String var3, String var4, boolean var5);

   public SparkSession getSparkSession() {
      return this.sparkSession;
   }

   static {
      KAFKA_POST_0_9_TO_PRE_0_9_CONFIG_CHANGES.put("earliest", "smallest");
      KAFKA_POST_0_9_TO_PRE_0_9_CONFIG_CHANGES.put("latest", "largest");
   }

   public abstract class JavaStreamingContextFactoryImpl implements JavaStreamingContextFactory {
      final SparkConf sparkConf;
      final long duration;
      final String metaDataBrokerList;
      final String topic;
      final int numberOfPartitions;
      final String groupId;
      final boolean shouldOutputLogsToStdout;
      final int maxRatePerPartition;
      final Map extraKafkaConfigs;
      SparkSession session;
      String autoOffsetValue;

      public JavaStreamingContextFactoryImpl(SparkConf sparkConf, long duration, String metaDataBrokerList, String topic, int numberOfPartitions, String groupId, String autoOffsetValue, boolean shouldOutputLogsToStdout, int maxRatePerPartition, Map extraKafkaConfigs) {
         this.sparkConf = sparkConf;
         this.duration = duration;
         this.metaDataBrokerList = metaDataBrokerList;
         this.topic = topic;
         this.numberOfPartitions = numberOfPartitions;
         this.autoOffsetValue = autoOffsetValue;
         this.shouldOutputLogsToStdout = shouldOutputLogsToStdout;
         this.groupId = groupId;
         this.maxRatePerPartition = maxRatePerPartition;
         this.extraKafkaConfigs = extraKafkaConfigs;
      }

      public JavaStreamingContext create() {
         this.sparkConf.set("spark.streaming.kafka.maxRatePerPartition", String.valueOf(this.maxRatePerPartition));
         this.sparkConf.set("spark.driver.userClassPathFirst", "true");
         this.sparkConf.set("spark.executor.userClassPathFirst", "true");
         this.session = SparkSession.builder().config(this.sparkConf).getOrCreate();
         JavaStreamingContext result = new JavaStreamingContext(new JavaSparkContext(this.session.sparkContext()), new Duration(this.duration));
         Map props = new HashMap();
         props.put("group.id", this.groupId);
         props.put("key.deserializer", "org.apache.kafka.common.serialization.ByteArrayDeserializer");
         props.put("value.deserializer", "org.apache.kafka.common.serialization.ByteArrayDeserializer");
         Iterator var3 = props.entrySet().iterator();

         while(var3.hasNext()) {
            Map.Entry map = (Map.Entry)var3.next();
            SparkStreamingBinding.logMessage(Utils.format("Adding extra kafka config, {}:{}", map.getKey(), map.getValue()), this.shouldOutputLogsToStdout);
         }

         SparkStreamingBinding.logMessage("Meta data broker list " + this.metaDataBrokerList, this.shouldOutputLogsToStdout);
         SparkStreamingBinding.logMessage("Topic is " + this.topic, this.shouldOutputLogsToStdout);
         SparkStreamingBinding.logMessage("Auto offset reset is set to " + this.autoOffsetValue, this.shouldOutputLogsToStdout);
         return this.createDStream(result, props);
      }

      public SparkSession getSparkSession() {
         return this.session;
      }

      public abstract JavaStreamingContext createDStream(JavaStreamingContext var1, Map var2);
   }
}
