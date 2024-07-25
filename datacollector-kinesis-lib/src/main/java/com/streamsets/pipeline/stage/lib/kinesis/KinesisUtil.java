package com.streamsets.pipeline.stage.lib.kinesis;

import com.amazonaws.AmazonClientException;
import com.amazonaws.ClientConfiguration;
import com.amazonaws.client.builder.AwsClientBuilder;
import com.amazonaws.regions.Regions;
import com.amazonaws.services.dynamodbv2.model.BillingMode;
import com.amazonaws.services.kinesis.AmazonKinesis;
import com.amazonaws.services.kinesis.AmazonKinesisClientBuilder;
import com.amazonaws.services.kinesis.clientlibrary.lib.worker.KinesisClientLibConfiguration;
import com.amazonaws.services.kinesis.clientlibrary.types.UserRecord;
import com.amazonaws.services.kinesis.model.GetRecordsRequest;
import com.amazonaws.services.kinesis.model.GetRecordsResult;
import com.amazonaws.services.kinesis.model.GetShardIteratorRequest;
import com.amazonaws.services.kinesis.model.GetShardIteratorResult;
import com.amazonaws.services.kinesis.model.Record;
import com.amazonaws.services.kinesis.model.Shard;
import com.amazonaws.services.kinesis.model.StreamDescription;
import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.lineage.EndPointType;
import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.api.lineage.LineageSpecificAttribute;
import com.streamsets.pipeline.lib.lineage.LineageEventKeyType;
import com.streamsets.pipeline.lib.lineage.LineageEventValueType;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.stage.lib.aws.AWSKinesisUtil;
import com.streamsets.pipeline.stage.lib.aws.AWSUtil;
import com.streamsets.pipeline.stage.origin.kinesis.Groups;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KinesisUtil {
   private static final Logger LOG = LoggerFactory.getLogger(KinesisUtil.class);
   public static final int KB = 1024;
   public static final int ONE_MB = 1048576;
   public static final String KINESIS_CONFIG_BEAN = "kinesisConfig";
   public static final String KINESIS_CONFIG_BEAN_CONNECTION = "kinesisConfig.connection";
   public static final String LEASE_TABLE_BEAN = "leaseTable";
   public static final Pattern REGION_PATTERN = Pattern.compile("(?:https?://)?[\\w-]*\\.?kinesis\\.([\\w-]+)(?:\\.vpce)?\\.amazonaws\\.com");

   private KinesisUtil() {
   }

   public static long checkStreamExists(ClientConfiguration awsClientConfig, AwsKinesisStreamConnection kinesisConnection, String streamName, List issues, Stage.Context context) {
      long numShards = 0L;

      try {
         numShards = getShardCount(awsClientConfig, kinesisConnection, streamName, context);
      } catch (StageException | AmazonClientException var8) {
         LOG.error(Errors.KINESIS_01.getMessage(), var8);
         issues.add(context.createConfigIssue(Groups.KINESIS.name(), "kinesisConfig.streamName", Errors.KINESIS_01, new Object[]{var8.toString()}));
      }

      return numShards;
   }

   public static long getShardCount(ClientConfiguration awsClientConfig, AwsKinesisStreamConnection conn, String streamName, Stage.Context context) {
      AmazonKinesis kinesisClient = getKinesisClient(awsClientConfig, conn, context);

      try {
         long numShards = 0L;
         String lastShardId = null;

         StreamDescription description;
         do {
            if (lastShardId == null) {
               description = kinesisClient.describeStream(streamName).getStreamDescription();
            } else {
               description = kinesisClient.describeStream(streamName, lastShardId).getStreamDescription();
            }

            Iterator var9 = description.getShards().iterator();

            while(var9.hasNext()) {
               Shard shard = (Shard)var9.next();
               if (shard.getSequenceNumberRange().getEndingSequenceNumber() == null) {
                  ++numShards;
               }
            }

            int pageSize = description.getShards().size();
            lastShardId = ((Shard)description.getShards().get(pageSize - 1)).getShardId();
         } while(description.getHasMoreShards());

         LOG.debug("Connected successfully to stream: '{}' with '{}' shards.", streamName, numShards);
         long var15 = numShards;
         return var15;
      } finally {
         kinesisClient.shutdown();
      }
   }

   private static AmazonKinesis getKinesisClient(ClientConfiguration awsClientConfig, KinesisStreamConfigBean conf, Stage.Context context) {
      return getKinesisClient(awsClientConfig, conf.connection, context);
   }

   private static AmazonKinesis getKinesisClient(ClientConfiguration awsClientConfig, AwsKinesisStreamConnection connection, Stage.Context context) {
      AmazonKinesisClientBuilder builder = (AmazonKinesisClientBuilder)AmazonKinesisClientBuilder.standard().withClientConfiguration((ClientConfiguration)Preconditions.checkNotNull(awsClientConfig));
      Regions region = AWSUtil.getRegion(connection.region, connection.endpoint);
      if (region == null) {
         builder.withEndpointConfiguration(new AwsClientBuilder.EndpointConfiguration(connection.endpoint, null));
      } else {
         builder.withRegion(region);
      }

      return (AmazonKinesis)((AmazonKinesisClientBuilder)builder.withCredentials(AWSKinesisUtil.getCredentialsProvider(connection.awsConfig, context, region, connection.endpoint))).build();
   }

   public static String getLastShardId(ClientConfiguration awsClientConfig, KinesisStreamConfigBean conf, String streamName, Stage.Context context) {
      AmazonKinesis kinesisClient = getKinesisClient(awsClientConfig, conf, context);
      String lastShardId = null;

      String var11;
      try {
         StreamDescription description;
         do {
            if (lastShardId == null) {
               description = kinesisClient.describeStream(streamName).getStreamDescription();
            } else {
               description = kinesisClient.describeStream(streamName, lastShardId).getStreamDescription();
            }

            int pageSize = description.getShards().size();
            lastShardId = ((Shard)description.getShards().get(pageSize - 1)).getShardId();
         } while(description.getHasMoreShards());

         var11 = lastShardId;
      } finally {
         kinesisClient.shutdown();
      }

      return var11;
   }

   public static List getPreviewRecords(ClientConfiguration awsClientConfig, KinesisStreamConfigBean conf, int maxBatchSize, GetShardIteratorRequest getShardIteratorRequest, Stage.Context context) {
      AmazonKinesis kinesisClient = getKinesisClient(awsClientConfig, conf, context);
      GetShardIteratorResult getShardIteratorResult = kinesisClient.getShardIterator(getShardIteratorRequest);
      String shardIterator = getShardIteratorResult.getShardIterator();
      GetRecordsRequest getRecordsRequest = new GetRecordsRequest();
      getRecordsRequest.setShardIterator(shardIterator);
      getRecordsRequest.setLimit(maxBatchSize);
      GetRecordsResult getRecordsResult = kinesisClient.getRecords(getRecordsRequest);
      return getRecordsResult.getRecords();
   }

   public static List processKinesisRecord(String shardId, Record kRecord, DataParserFactory parserFactory) throws DataParserException, IOException {
      String recordId = createKinesisRecordId(shardId, kRecord);
      DataParser parser = parserFactory.getParser(recordId, kRecord.getData().array());
      List records = new ArrayList();

      com.streamsets.pipeline.api.Record r;
      while((r = parser.parse()) != null) {
         records.add(r);
      }

      parser.close();
      return records;
   }

   public static String createKinesisRecordId(String shardId, Record record) {
      return shardId + "::" + record.getPartitionKey() + "::" + record.getSequenceNumber() + "::" + ((UserRecord)record).getSubSequenceNumber();
   }

   public static void addAdditionalKinesisClientConfiguration(KinesisClientLibConfiguration conf, Map additionalConfiguration, List issues, Stage.Context context) {
      Iterator var4 = additionalConfiguration.entrySet().iterator();

      while(var4.hasNext()) {
         Map.Entry property = (Map.Entry)var4.next();

         try {
            switch (AdditionalClientConfiguration.getName((String)property.getKey())) {
               case FAIL_OVER_TIME_MILLIS:
                  conf.withFailoverTimeMillis(Long.parseLong((String)property.getValue()));
                  break;
               case TASK_BACKOFF_TIME_MILLIS:
                  conf.withTaskBackoffTimeMillis(Long.parseLong((String)property.getValue()));
                  break;
               case METRICS_BUFFER_TIME_MILLIS:
                  conf.withMetricsBufferTimeMillis(Long.parseLong((String)property.getValue()));
                  break;
               case METRICS_MAX_QUEUE_SIZE:
                  conf.withMetricsMaxQueueSize(Integer.parseInt((String)property.getValue()));
                  break;
               case VALIDATE_SEQUENCE_NUMBER_BEFORE_CHECK_POINTING:
                  conf.withValidateSequenceNumberBeforeCheckpointing(Boolean.parseBoolean((String)property.getValue()));
                  break;
               case SHUTDOWN_GRACE_MILLIS:
                  conf.withShutdownGraceMillis(Long.parseLong((String)property.getValue()));
                  break;
               case BILLING_MODE:
                  BillingMode billingMode = BillingMode.fromValue((String)property.getValue());
                  conf.withBillingMode(billingMode);
                  break;
               case TIME_OUT_IN_SECONDS:
                  conf.withTimeoutInSeconds(Integer.parseInt((String)property.getValue()));
                  break;
               case RETRY_GET_RECORDS_IN_SECONDS:
                  conf.withRetryGetRecordsInSeconds(Integer.parseInt((String)property.getValue()));
                  break;
               case MAX_GET_RECORDS_THREAD_POOL:
                  conf.withMaxGetRecordsThreadPool(Integer.parseInt((String)property.getValue()));
                  break;
               case MAX_LEASE_RENEWAL_THREADS:
                  conf.withMaxLeaseRenewalThreads(Integer.parseInt((String)property.getValue()));
                  break;
               case LOG_WARNING_FOR_TASK_AFTER_MILLIS:
                  conf.withLogWarningForTaskAfterMillis(Long.parseLong((String)property.getValue()));
                  break;
               case LIST_SHARDS_BACK_OFF_TIME_IN_MILLIS:
                  conf.withListShardsBackoffTimeInMillis(Long.parseLong((String)property.getValue()));
                  break;
               case MAX_LIST_SHARDS_RETRY_ATTEMPTS:
                  conf.withMaxListShardsRetryAttempts(Integer.parseInt((String)property.getValue()));
                  break;
               case CLEAN_UP_LEASES_UPON_SHARD_COMPLETION:
                  conf.withCleanupLeasesUponShardCompletion(Boolean.parseBoolean((String)property.getValue()));
                  break;
               default:
                  LOG.error(Errors.KINESIS_21.getMessage(), property.getKey());
            }
         } catch (IllegalArgumentException var7) {
            LOG.error(Utils.format(Errors.KINESIS_25.getMessage(), new Object[]{var7.toString()}), var7);
            issues.add(context.createConfigIssue(Groups.KINESIS.name(), "kinesisConfig.kinesisConsumerConfigs", Errors.KINESIS_25, new Object[]{var7.toString()}));
         }
      }

   }

   public static void publishLineageEvent(Stage.Context context, KinesisStreamConfigBean conf, LineageEventType type) {
      LineageEvent event = context.createLineageEvent(type);
      event.setSpecificAttribute(LineageSpecificAttribute.ENDPOINT_TYPE, EndPointType.KINESIS.name());
      event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, context.getStageInfo().getName());
      event.setSpecificAttribute(LineageSpecificAttribute.ENTITY_NAME, conf.connection.awsConfig.roleARN.get());
      Map props = new HashMap();
      props.put(LineageEventKeyType.ASSET.getLabel(), LineageEventValueType.STREAM.getLabel());
      props.put(LineageEventKeyType.LEVEL_1.getLabel(), "kinesis");
      props.put(LineageEventKeyType.LEVEL_2.getLabel(), "kinesis");
      props.put(LineageEventKeyType.LEVEL_3.getLabel(), conf.streamName);
      event.setProperties(props);
      context.publishLineageEvent(event);
   }
}
