package com.streamsets.pipeline;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Utils {
   private static final Logger LOG = LoggerFactory.getLogger(Utils.class);
   private static final Map TEMPLATES = new ConcurrentHashMap();
   private static final String TOKEN = "{}";
   public static final String CLUSTER_HDFS_CONFIG_BEAN_PREFIX = "clusterHDFSConfigBean.";
   public static final String CLUSTER_HDFS_DATA_FORMAT_CONFIG_PREFIX = "clusterHDFSConfigBean.dataFormatConfig.";
   public static final String KAFKA_CONFIG_BEAN_PREFIX = "kafkaConfigBean.";
   public static final String KAFKA_CONNECTION_CONFIG_BEAN_PREFIX = "kafkaConfigBean.connectionConfig.connection.";
   public static final String KAFKA_DATA_FORMAT_CONFIG_BEAN_PREFIX = "kafkaConfigBean.dataFormatConfig.";
   public static final String MAPR_STREAMS_SOURCE_CONFIG_BEAN_PREFIX = "maprstreamsSourceConfigBean.";
   public static final String MAPR_STREAMS_DATA_FORMAT_CONFIG_BEAN_PREFIX = "maprstreamsSourceConfigBean.dataFormatConfig.";
   private static final String NO_OF_PARTITIONS = "partitionCount";

   private Utils() {
   }

   public static Object checkNotNull(Object value, Object varName) {
      if (value == null) {
         throw new NullPointerException(varName + " cannot be null");
      } else {
         return value;
      }
   }

   public static void checkArgument(boolean expression, String msg, Object... params) {
      if (!expression) {
         throw new IllegalArgumentException(msg != null ? format(msg, params) : "");
      }
   }

   public static void checkState(boolean expression, String msg, Object... params) {
      if (!expression) {
         throw new IllegalStateException(msg != null ? format(msg, params) : "");
      }
   }

   static String[] prepareTemplate(String template) {
      List list = new ArrayList();
      int pos = 0;

      for(int nextToken = template.indexOf("{}", pos); nextToken > -1 && pos < template.length(); nextToken = template.indexOf("{}", pos)) {
         list.add(template.substring(pos, nextToken));
         pos = nextToken + "{}".length();
      }

      list.add(template.substring(pos));
      return (String[])list.toArray(new String[list.size()]);
   }

   public static String format(String template, Object... args) {
      String[] templateArr = (String[])TEMPLATES.get(template);
      if (templateArr == null) {
         templateArr = prepareTemplate(template);
         TEMPLATES.put(template, templateArr);
      }

      StringBuilder sb = new StringBuilder(template.length() * 2);

      for(int i = 0; i < templateArr.length; ++i) {
         sb.append(templateArr[i]);
         if (args != null && i < templateArr.length - 1) {
            sb.append(i < args.length ? args[i] : "{}");
         }
      }

      return sb.toString();
   }

   public static Object checkArgumentNotNull(Object arg, Object msg) {
      if (arg == null) {
         throw new IllegalArgumentException(msg != null ? msg.toString() : "");
      } else {
         return arg;
      }
   }

   public static String getPropertyOrEmptyString(Properties properties, String name) {
      return properties.getProperty(name, "").trim();
   }

   public static String getPropertyNotNull(Properties properties, String name) {
      String val = (String)checkArgumentNotNull(properties.getProperty(name), "Property " + name + " cannot be null");
      LOG.info("Value of property: " + name + " is " + val);
      return val.trim();
   }

   public static String getHdfsDataFormat(Properties properties) {
      return getPropertyNotNull(properties, "clusterHDFSConfigBean.dataFormat");
   }

   public static String getHdfsCsvHeader(Properties properties) {
      return getPropertyOrEmptyString(properties, "clusterHDFSConfigBean.dataFormatConfig.csvHeader");
   }

   public static int getHdfsMaxBatchSize(Properties properties) {
      String maxBatchAsString = properties.getProperty("clusterHDFSConfigBean.maxBatchSize", "1000").trim();

      try {
         return Integer.parseInt(maxBatchAsString);
      } catch (NumberFormatException var4) {
         String msg = "Invalid clusterHDFSConfigBean.maxBatchSize '" + maxBatchAsString + "' : " + var4;
         throw new IllegalArgumentException(msg, var4);
      }
   }

   public static int getKafkaPartitionRateLimit(Properties properties) {
      String rateLimitAsString = properties.getProperty("kafkaConfigBean.maxRatePerPartition", "1000").trim();

      try {
         return Integer.parseInt(rateLimitAsString);
      } catch (NumberFormatException var4) {
         String msg = "Invalid kafkaConfigBean.maxRatePerPartition '" + rateLimitAsString + "' : " + var4;
         throw new IllegalArgumentException(msg, var4);
      }
   }

   public static String getKafkaTopic(Properties properties) {
      return getPropertyNotNull(properties, "kafkaConfigBean.topic");
   }

   public static String getKafkaConsumerGroup(Properties properties) {
      return getPropertyNotNull(properties, "kafkaConfigBean.consumerGroup");
   }

   public static String getMaprStreamsTopic(Properties properties) {
      return getPropertyNotNull(properties, "maprstreamsSourceConfigBean.topic");
   }

   public static String getMaprStreamsConsumerGroup(Properties properties) {
      return getPropertyNotNull(properties, "maprstreamsSourceConfigBean.consumerGroup");
   }

   public static String getKafkaMetadataBrokerList(Properties properties) {
      return getPropertyNotNull(properties, "kafkaConfigBean.metadataBrokerList");
   }

   public static int getKafkaMaxBatchSize(Properties properties) {
      String maxBatchAsString = properties.getProperty("kafkaConfigBean.maxBatchSize", "1000").trim();

      try {
         return Integer.parseInt(maxBatchAsString);
      } catch (NumberFormatException var4) {
         String msg = "Invalid kafkaConfigBean.maxBatchSize '" + maxBatchAsString + "' : " + var4;
         throw new IllegalArgumentException(msg, var4);
      }
   }

   public static int getMaprStreamsMaxBatchSize(Properties properties) {
      String maxBatchAsString = properties.getProperty("maprstreamsSourceConfigBean.maxBatchSize", "1000").trim();

      try {
         return Integer.parseInt(maxBatchAsString);
      } catch (NumberFormatException var4) {
         String msg = "Invalid maprstreamsSourceConfigBean.maxBatchSize '" + maxBatchAsString + "' : " + var4;
         throw new IllegalArgumentException(msg, var4);
      }
   }

   public static int getMaprStreamsRateLimit(Properties properties) {
      String maxRateAsString = properties.getProperty("maprstreamsSourceConfigBean.maxRatePerPartition", "1000").trim();

      try {
         return Integer.parseInt(maxRateAsString);
      } catch (NumberFormatException var4) {
         String msg = "Invalid maprstreamsSourceConfigBean.maxRatePerPartition '" + maxRateAsString + "' : " + var4;
         throw new IllegalArgumentException(msg, var4);
      }
   }

   public static long getKafkaMaxWaitTime(Properties properties) {
      String durationAsString = properties.getProperty("kafkaConfigBean.maxWaitTime", "2000").trim();

      try {
         return Long.parseLong(durationAsString);
      } catch (NumberFormatException var4) {
         String msg = "Invalid kafkaConfigBean.maxWaitTime '" + durationAsString + "' : " + var4;
         throw new IllegalArgumentException(msg, var4);
      }
   }

   public static long getMaprStreamsWaitTime(Properties properties) {
      String durationAsString = properties.getProperty("maprstreamsSourceConfigBean.maxWaitTime", "2000").trim();

      try {
         return Long.parseLong(durationAsString);
      } catch (NumberFormatException var4) {
         String msg = "Invalid maprstreamsSourceConfigBean.maxWaitTime '" + durationAsString + "' : " + var4;
         throw new IllegalArgumentException(msg, var4);
      }
   }

   public static Map getExtraKafkaConfigs(Properties properties) {
      return (Map)properties.entrySet().stream().filter((e) -> {
         return e.getKey().toString().startsWith("EXTRA_KAFKA_CONFIG_PREFIX_");
      }).collect(Collectors.toMap((e) -> {
         return e.getKey().toString().replaceFirst("EXTRA_KAFKA_CONFIG_PREFIX_", "");
      }, (e) -> {
         return e.getValue().toString();
      }));
   }

   public static int getNumberOfPartitions(Properties properties) {
      String numExecutors = properties.getProperty("partitionCount").trim();

      try {
         return Integer.parseInt(numExecutors);
      } catch (NumberFormatException var4) {
         String msg = "Invalid parallelism/Number of executors : " + var4;
         throw new IllegalArgumentException(msg, var4);
      }
   }

   public static String getKafkaAutoOffsetValue(Properties properties) {
      return getPropertyOrEmptyString(properties, "kafkaConfigBean.auto.offset.reset");
   }
}
