package com.streamsets.pipeline.stage.origin.kinesis;

import com.amazonaws.AmazonClientException;
import com.amazonaws.ClientConfiguration;
import com.amazonaws.auth.AWSCredentialsProvider;
import com.amazonaws.client.builder.AwsClientBuilder;
import com.amazonaws.regions.Regions;
import com.amazonaws.services.cloudwatch.AmazonCloudWatch;
import com.amazonaws.services.cloudwatch.AmazonCloudWatchClientBuilder;
import com.amazonaws.services.dynamodbv2.AmazonDynamoDB;
import com.amazonaws.services.dynamodbv2.AmazonDynamoDBClientBuilder;
import com.amazonaws.services.dynamodbv2.document.DynamoDB;
import com.amazonaws.services.dynamodbv2.document.Table;
import com.amazonaws.services.dynamodbv2.model.AmazonDynamoDBException;
import com.amazonaws.services.dynamodbv2.model.CreateTableRequest;
import com.amazonaws.services.dynamodbv2.model.DescribeTableRequest;
import com.amazonaws.services.dynamodbv2.model.DescribeTableResult;
import com.amazonaws.services.dynamodbv2.model.LimitExceededException;
import com.amazonaws.services.dynamodbv2.model.ProvisionedThroughput;
import com.amazonaws.services.dynamodbv2.model.ResourceInUseException;
import com.amazonaws.services.dynamodbv2.model.ResourceNotFoundException;
import com.amazonaws.services.dynamodbv2.model.TableStatus;
import com.amazonaws.services.dynamodbv2.model.Tag;
import com.amazonaws.services.dynamodbv2.model.TagResourceRequest;
import com.amazonaws.services.kinesis.clientlibrary.interfaces.v2.IRecordProcessorFactory;
import com.amazonaws.services.kinesis.clientlibrary.lib.worker.InitialPositionInStream;
import com.amazonaws.services.kinesis.clientlibrary.lib.worker.KinesisClientLibConfiguration;
import com.amazonaws.services.kinesis.clientlibrary.lib.worker.Worker;
import com.amazonaws.services.kinesis.clientlibrary.types.UserRecord;
import com.amazonaws.services.kinesis.leases.impl.KinesisClientLeaseSerializer;
import com.amazonaws.services.kinesis.metrics.interfaces.IMetricsFactory;
import com.amazonaws.services.kinesis.model.GetShardIteratorRequest;
import com.amazonaws.services.kinesis.model.Record;
import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Joiner;
import com.google.common.base.Throwables;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BasePushSource;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.stage.lib.aws.AWSKinesisUtil;
import com.streamsets.pipeline.stage.lib.aws.AWSUtil;
import com.streamsets.pipeline.stage.lib.aws.AwsRegion;
import com.streamsets.pipeline.stage.lib.kinesis.AdditionalClientConfiguration;
import com.streamsets.pipeline.stage.lib.kinesis.Errors;
import com.streamsets.pipeline.stage.lib.kinesis.KinesisUtil;
import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.stream.Collectors;
import org.apache.commons.lang.StringUtils;
import org.awaitility.Awaitility;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KinesisSource extends BasePushSource {
   private static final Logger LOG = LoggerFactory.getLogger(KinesisSource.class);
   private static final long DEFAULT_INITIAL_LEASE_TABLE_READ_CAPACITY = 10L;
   private static final long DEFAULT_INITIAL_LEASE_TABLE_WRITE_CAPACITY = 10L;
   private static final String KINESIS_DATA_FORMAT_CONFIG_PREFIX = "kinesisConfig.dataFormatConfig.";
   private final KinesisConsumerConfigBean conf;
   private final BlockingQueue error = new SynchronousQueue();
   private DataParserFactory parserFactory;
   private ExecutorService executor;
   private ClientConfiguration clientConfiguration;
   private KinesisClientLibConfiguration kclConfig;
   private AWSCredentialsProvider credentials;
   private AmazonDynamoDB dynamoDBClient;
   private AmazonCloudWatch cloudWatchClient;
   private IMetricsFactory metricsFactory = null;
   private Worker worker;
   private AtomicBoolean resetOffsetAttempted;
   private Regions kinesisRegion;

   public KinesisSource(KinesisConsumerConfigBean conf) {
      this.conf = conf;
   }

   protected List init() {
      List issues = super.init();
      if (this.conf.connection.region == AwsRegion.OTHER && (this.conf.connection.endpoint == null || this.conf.connection.endpoint.isEmpty())) {
         issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.KINESIS.name(), "kinesisConfig.connection.endpoint", Errors.KINESIS_09, new Object[0]));
         return issues;
      } else {
         Map kinesisConsumerValidConfigurations = this.conf.kinesisConsumerConfigs;
         Iterator var3 = this.conf.kinesisConsumerConfigs.entrySet().iterator();

         while(var3.hasNext()) {
            Map.Entry property = (Map.Entry)var3.next();
            if (!AdditionalClientConfiguration.propertyExists((String)property.getKey())) {
               issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.KINESIS.name(), "kinesisConfig.kinesisConsumerConfigs", Errors.KINESIS_24, new Object[]{property.getKey()}));
               kinesisConsumerValidConfigurations.remove(property.getKey());
            }
         }

         boolean clientConfigurationCredentialsCorrect = true;
         this.clientConfiguration = AWSKinesisUtil.getClientConfiguration(this.conf.connection.proxyConfig);

         try {
            KinesisUtil.checkStreamExists(this.clientConfiguration, this.conf.connection, this.conf.streamName, issues, this.getContext());
         } catch (StageException var6) {
            LOG.error(Utils.format(Errors.KINESIS_12.getMessage(), new Object[]{var6.toString()}), var6);
            issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.KINESIS.name(), "kinesisConfig.connection.awsConfig.awsAccessKeyId", Errors.KINESIS_12, new Object[]{var6.toString()}));
            clientConfigurationCredentialsCorrect = false;
         }

         if (kinesisConsumerValidConfigurations != null) {
            AWSKinesisUtil.addAdditionalClientConfiguration(this.clientConfiguration, kinesisConsumerValidConfigurations, issues, this.getContext());
            if (clientConfigurationCredentialsCorrect) {
               try {
                  KinesisUtil.checkStreamExists(this.clientConfiguration, this.conf.connection, this.conf.streamName, issues, this.getContext());
               } catch (StageException var5) {
                  LOG.error(Utils.format(Errors.KINESIS_23.getMessage(), new Object[]{var5.toString()}), var5);
                  issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.KINESIS.name(), "kinesisConfig.kinesisConsumerConfigs", Errors.KINESIS_23, new Object[]{var5.toString()}));
               }
            }
         }

         this.conf.dataFormatConfig.stringBuilderPoolSize = this.getNumberOfThreads();
         if (issues.isEmpty()) {
            this.conf.dataFormatConfig.init(this.getContext(), this.conf.dataFormat, Groups.KINESIS.name(), "kinesisConfig.dataFormatConfig.", 1048576, issues);
            this.parserFactory = this.conf.dataFormatConfig.getParserFactory();
         }

         this.kinesisRegion = AWSUtil.getRegion(this.conf.connection.region, this.conf.connection.endpoint);
         this.credentials = AWSKinesisUtil.getCredentialsProvider(this.conf.connection.awsConfig, this.getContext(), this.kinesisRegion, this.conf.connection.endpoint);
         issues.addAll(this.buildDynamoDBClient());
         issues.addAll(this.buildCloudWatchClient());
         this.resetOffsetAttempted = new AtomicBoolean(false);
         this.kclConfig = new KinesisClientLibConfiguration(this.conf.applicationName, this.conf.streamName, this.credentials, this.getWorkerId());
         if (kinesisConsumerValidConfigurations != null) {
            KinesisUtil.addAdditionalKinesisClientConfiguration(this.kclConfig, kinesisConsumerValidConfigurations, issues, this.getContext());
         }

         if (issues.isEmpty()) {
            KinesisUtil.publishLineageEvent(this.getContext(), this.conf, LineageEventType.ENTITY_READ);
         }

         return issues;
      }
   }

   private List buildCloudWatchClient() {
      List issues = new ArrayList();
      if (this.conf.useCloudWatchEndpoint && this.conf.cloudWatchConnection.region == AwsRegion.OTHER && StringUtils.isBlank(this.conf.cloudWatchConnection.endpoint)) {
         issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.KINESIS.name(), "kinesisConfig.cloudWatchConnection.endpoint", Errors.KINESIS_26, new Object[]{"CloudWatch", "CloudWatch"}));
         return issues;
      } else {
         try {
            AmazonCloudWatchClientBuilder cloudWatchBuilder = (AmazonCloudWatchClientBuilder)AmazonCloudWatchClientBuilder.standard().withClientConfiguration(this.clientConfiguration);
            if (this.conf.useCloudWatchEndpoint) {
               Regions cloudWatchRegion = AWSUtil.getRegion(this.conf.cloudWatchConnection.region, this.conf.cloudWatchConnection.endpoint);
               if (cloudWatchRegion == null) {
                  cloudWatchBuilder.withEndpointConfiguration(new AwsClientBuilder.EndpointConfiguration(this.conf.cloudWatchConnection.endpoint, null));
               } else {
                  cloudWatchBuilder.withRegion(cloudWatchRegion);
               }
            } else if (this.kinesisRegion == null) {
               cloudWatchBuilder.withEndpointConfiguration(new AwsClientBuilder.EndpointConfiguration(this.conf.connection.endpoint, null));
            } else {
               cloudWatchBuilder.withRegion(this.kinesisRegion);
            }

            cloudWatchBuilder.withCredentials(this.credentials);
            this.cloudWatchClient = (AmazonCloudWatch)cloudWatchBuilder.build();
         } catch (StageException var4) {
            LOG.error(Utils.format(Errors.KINESIS_12.getMessage(), new Object[]{var4.toString()}), var4);
            issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.KINESIS.name(), "kinesisConfig.connection.awsConfig.awsAccessKeyId", Errors.KINESIS_12, new Object[]{var4.toString()}));
         }

         return issues;
      }
   }

   private List buildDynamoDBClient() {
      List issues = new ArrayList();
      if (this.conf.useDynamoDBEndpoint && this.conf.dynamoDBConnection.region == AwsRegion.OTHER && StringUtils.isBlank(this.conf.cloudWatchConnection.endpoint)) {
         issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.KINESIS.name(), "kinesisConfig.dynamoDBConnection.endpoint", Errors.KINESIS_26, new Object[]{"DynamoDB", "DynamoDB"}));
         return issues;
      } else {
         try {
            AmazonDynamoDBClientBuilder dynamoBuilder = (AmazonDynamoDBClientBuilder)AmazonDynamoDBClientBuilder.standard().withClientConfiguration(this.clientConfiguration);
            if (this.conf.useDynamoDBEndpoint) {
               Regions dynamoDBRegion = AWSUtil.getRegion(this.conf.dynamoDBConnection.region, this.conf.dynamoDBConnection.endpoint);
               if (dynamoDBRegion == null) {
                  dynamoBuilder.withEndpointConfiguration(new AwsClientBuilder.EndpointConfiguration(this.conf.dynamoDBConnection.endpoint, null));
               } else {
                  dynamoBuilder.withRegion(dynamoDBRegion);
               }
            } else if (this.kinesisRegion == null) {
               dynamoBuilder.withEndpointConfiguration(new AwsClientBuilder.EndpointConfiguration(this.conf.connection.endpoint, null));
            } else {
               dynamoBuilder.withRegion(this.kinesisRegion);
            }

            dynamoBuilder.withCredentials(this.credentials);
            this.dynamoDBClient = (AmazonDynamoDB)dynamoBuilder.build();
         } catch (StageException var4) {
            LOG.error(Utils.format(Errors.KINESIS_12.getMessage(), new Object[]{var4.toString()}), var4);
            issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.KINESIS.name(), "kinesisConfig.connection.awsConfig.awsAccessKeyId", Errors.KINESIS_12, new Object[]{var4.toString()}));
         }

         return issues;
      }
   }

   @VisibleForTesting
   void setDynamoDBClient(AmazonDynamoDB client) {
      this.dynamoDBClient = client;
   }

   @VisibleForTesting
   void setMetricsFactory(IMetricsFactory metricsFactory) {
      this.metricsFactory = metricsFactory;
   }

   @VisibleForTesting
   Map getAdditionalProperties() {
      Map additionalProperties = new HashMap();
      additionalProperties.put("maxConsecutiveRetriesBeforeThrottling", Integer.toString(this.clientConfiguration.getMaxConnections()));
      additionalProperties.put("maxLeaseRenewalThreads", Integer.toString(this.kclConfig.getMaxLeaseRenewalThreads()));
      return additionalProperties;
   }

   private Worker createKinesisWorker(IRecordProcessorFactory recordProcessorFactory, int maxBatchSize) {
      this.kclConfig.withMaxRecords(maxBatchSize).withCallProcessRecordsEvenForEmptyRecordList(false).withIdleTimeBetweenReadsInMillis(this.conf.idleTimeBetweenReads).withKinesisClientConfig(this.clientConfiguration);
      if (this.conf.initialPositionInStream == InitialPositionInStream.AT_TIMESTAMP) {
         this.kclConfig.withTimestampAtInitialPositionInStream(new Date(this.conf.initialTimestamp));
      } else if (this.conf.initialPositionInStream == InitialPositionInStream.LATEST || this.conf.initialPositionInStream == InitialPositionInStream.TRIM_HORIZON) {
         this.kclConfig.withInitialPositionInStream(this.conf.initialPositionInStream);
      }

      if (this.kinesisRegion == null) {
         Matcher matcher = KinesisUtil.REGION_PATTERN.matcher(this.conf.connection.endpoint);
         if (matcher.find()) {
            this.kclConfig.withRegionName(matcher.group(1));
            this.kclConfig.withKinesisEndpoint(this.conf.connection.endpoint.substring(matcher.start(), matcher.end()));
         }
      } else {
         this.kclConfig.withRegionName(this.kinesisRegion.getName());
      }

      return (new Worker.Builder()).recordProcessorFactory(recordProcessorFactory).metricsFactory(this.metricsFactory).dynamoDBClient(this.dynamoDBClient).cloudWatchClient(this.cloudWatchClient).execService(this.executor).config(this.kclConfig).build();
   }

   private String getWorkerId() {
      String hostname = "unknownHostname";

      try {
         hostname = InetAddress.getLocalHost().getCanonicalHostName();
      } catch (UnknownHostException var3) {
      }

      return hostname + ":" + UUID.randomUUID();
   }

   private void previewProcess(int maxBatchSize, BatchMaker batchMaker) throws IOException {
      String shardId = KinesisUtil.getLastShardId(this.clientConfiguration, this.conf, this.conf.streamName, this.getContext());
      GetShardIteratorRequest getShardIteratorRequest = new GetShardIteratorRequest();
      getShardIteratorRequest.setStreamName(this.conf.streamName);
      getShardIteratorRequest.setShardId(shardId);
      getShardIteratorRequest.setShardIteratorType(this.conf.initialPositionInStream.name());
      if (this.conf.initialPositionInStream == InitialPositionInStream.AT_TIMESTAMP) {
         getShardIteratorRequest.setTimestamp(new Date(this.conf.initialTimestamp));
      }

      if (!((PushSource.Context)this.getContext()).isPreview() && this.conf.maxBatchSize > maxBatchSize) {
         ((PushSource.Context)this.getContext()).reportError(Errors.KINESIS_18, new Object[]{maxBatchSize});
      }

      List results = KinesisUtil.getPreviewRecords(this.clientConfiguration, this.conf, Math.min(this.conf.maxBatchSize, maxBatchSize), getShardIteratorRequest, this.getContext());
      int batchSize = Math.min(results.size(), maxBatchSize);

      for(int index = 0; index < batchSize; ++index) {
         Record record = (Record)results.get(index);
         UserRecord userRecord = new UserRecord(record);
         List var10000 = KinesisUtil.processKinesisRecord(getShardIteratorRequest.getShardId(), userRecord, this.parserFactory);
         Objects.requireNonNull(batchMaker);
         var10000.forEach((x$0) -> {
            batchMaker.addRecord(x$0, new String[0]);
         });
      }

   }

   private boolean shutDownResourcesAndReturnInterrupted() {
      AtomicBoolean interrupted = new AtomicBoolean(false);
      Optional.ofNullable(this.worker).ifPresent((w) -> {
         try {
            boolean isStopped = (Boolean)w.startGracefulShutdown().get();
            if (!isStopped) {
               LOG.warn("Worker not stopped properly");
            }
         } catch (ExecutionException var3) {
            LOG.error("Exception while shutting down the worker", var3);
         } catch (InterruptedException var4) {
            LOG.warn("Interrupted while shutting down workers");
            interrupted.set(true);
         }

      });
      Optional.ofNullable(this.executor).ifPresent((exe) -> {
         if (!exe.isTerminated()) {
            LOG.info("Shutting down executor service");
            exe.shutdown();

            try {
               exe.awaitTermination(Long.MAX_VALUE, TimeUnit.NANOSECONDS);
            } catch (InterruptedException var3) {
               LOG.warn("Interrupted while shutting down executor");
               interrupted.set(true);
            }
         }

      });
      return interrupted.get();
   }

   public void destroy() {
      if (this.shutDownResourcesAndReturnInterrupted()) {
         LOG.error("Interrupted while shutting down");
      }

      if (this.parserFactory != null) {
         this.parserFactory.destroy();
      }

      super.destroy();
   }

   public int getNumberOfThreads() {
      return this.conf.maxRecordProcessors + 1;
   }

   public void produce(Map lastOffsets, int maxBatchSize) {
      if (((PushSource.Context)this.getContext()).isPreview()) {
         try {
            BatchContext previewBatchContext = ((PushSource.Context)this.getContext()).startBatch();
            BatchMaker previewBatchMaker = previewBatchContext.getBatchMaker();
            this.previewProcess(maxBatchSize, previewBatchMaker);
            ((PushSource.Context)this.getContext()).processBatch(previewBatchContext);
         } catch (DataParserException | IOException var5) {
            throw new StageException(Errors.KINESIS_10, new Object[]{var5.toString(), var5});
         }
      } else {
         this.resetOffsets(lastOffsets);
         this.createLeaseTableIfNotExists();
         this.executor = Executors.newFixedThreadPool(this.getNumberOfThreads());
         IRecordProcessorFactory recordProcessorFactory = new StreamSetsRecordProcessorFactory((PushSource.Context)this.getContext(), this.parserFactory, Math.min(this.conf.maxBatchSize, maxBatchSize), this.error, this.conf.throttleWaitTime, this.conf.throttleMaxRetries);
         this.worker = this.createKinesisWorker(recordProcessorFactory, Math.min(this.conf.maxBatchSize, maxBatchSize));
         this.executor.submit(this.worker);
         LOG.info("Launched KCL Worker for application: {}", this.worker.getApplicationName());

         try {
            ((Optional)CompletableFuture.supplyAsync(() -> {
               while(!((PushSource.Context)this.getContext()).isStopped()) {
                  try {
                     Throwable t = (Throwable)this.error.poll(100L, TimeUnit.MILLISECONDS);
                     if (t != null) {
                        return Optional.of(t);
                     }
                  } catch (InterruptedException var2) {
                     Thread.currentThread().interrupt();
                  }
               }

               return Optional.empty();
            }).get()).ifPresent((t) -> {
               throw Throwables.propagate(t);
            });
         } catch (ExecutionException | InterruptedException var6) {
            throw Throwables.propagate(var6);
         }
      }
   }

   private void createLeaseTableIfNotExists() {
      if (!this.leaseTableExists()) {
         DynamoDB dynamoDB = new DynamoDB(this.dynamoDBClient);
         KinesisClientLeaseSerializer leaseSerializer = new KinesisClientLeaseSerializer();
         CreateTableRequest createTableRequest = (new CreateTableRequest()).withTableName(this.conf.applicationName).withKeySchema(leaseSerializer.getKeySchema()).withAttributeDefinitions(leaseSerializer.getAttributeDefinitions()).withProvisionedThroughput((new ProvisionedThroughput()).withReadCapacityUnits(10L).withWriteCapacityUnits(10L));

         try {
            Table leaseTable = dynamoDB.createTable(createTableRequest);
            LOG.debug("Waiting up to 2 minutes for table creation and readiness");
            Awaitility.await().atMost(2L, TimeUnit.MINUTES).until(this::leaseTableExists);
            Collection tags = (Collection)this.conf.leaseTable.tags.entrySet().stream().map((e) -> {
               return (new Tag()).withKey((String)e.getKey()).withValue((String)e.getValue());
            }).collect(Collectors.toSet());
            if (!tags.isEmpty()) {
               TagResourceRequest tagRequest = (new TagResourceRequest()).withTags(tags).withResourceArn(leaseTable.getDescription().getTableArn());
               if (LOG.isInfoEnabled()) {
                  LOG.info("Tagging lease table {} with tags: '{}'", this.conf.applicationName, Joiner.on(",").withKeyValueSeparator("=").join(this.conf.leaseTable.tags));
               }

               this.dynamoDBClient.tagResource(tagRequest);
            }

         } catch (ResourceInUseException var7) {
            LOG.error(Errors.KINESIS_13.getMessage(), this.conf.applicationName);
            throw new StageException(Errors.KINESIS_13, new Object[]{this.conf.applicationName});
         } catch (LimitExceededException var8) {
            LOG.error(Errors.KINESIS_14.getMessage(), this.conf.applicationName, var8);
            throw new StageException(Errors.KINESIS_14, new Object[]{this.conf.applicationName, var8});
         } catch (AmazonClientException var9) {
            LOG.error(Errors.KINESIS_15.getMessage(), var9.toString(), var9);
            throw new StageException(Errors.KINESIS_15, new Object[]{var9.toString(), var9});
         }
      }
   }

   private boolean leaseTableExists() {
      DescribeTableRequest request = new DescribeTableRequest();
      request.setTableName(this.conf.applicationName);

      DescribeTableResult result;
      try {
         result = this.dynamoDBClient.describeTable(request);
      } catch (ResourceNotFoundException var4) {
         LOG.debug("Lease table '{}' does not exist", this.conf.applicationName);
         return false;
      }

      TableStatus tableStatus = TableStatus.fromValue(result.getTable().getTableStatus());
      LOG.debug("Lease table exists and is in '{}' state", tableStatus);
      return tableStatus == TableStatus.ACTIVE;
   }

   private void resetOffsets(Map lastOffsets) {
      if (lastOffsets.isEmpty() && !this.resetOffsetAttempted.getAndSet(true)) {
         DynamoDB dynamoDB = new DynamoDB(this.dynamoDBClient);
         Table offsetTable = dynamoDB.getTable(this.conf.applicationName);
         if (!this.tableExists(this.conf.applicationName)) {
            return;
         }

         try {
            offsetTable.delete();
            offsetTable.waitForDelete();
            LOG.info("Deleted DynamoDB table for application '{}' since reset offset was invoked.", this.conf.applicationName);
         } catch (AmazonDynamoDBException var5) {
            LOG.error(Errors.KINESIS_11.getMessage(), this.conf.applicationName, var5);
            throw new StageException(Errors.KINESIS_11, new Object[]{this.conf.applicationName, var5});
         } catch (InterruptedException var6) {
            LOG.error("Interrupted while waiting for table '{}' deletion", this.conf.applicationName, var6);
            Thread.currentThread().interrupt();
         }
      }

   }

   private boolean tableExists(String tableName) {
      try {
         this.dynamoDBClient.describeTable(tableName);
         return true;
      } catch (ResourceNotFoundException var3) {
         if (LOG.isDebugEnabled()) {
            LOG.debug("Table '{}' did not exist.", tableName, var3);
         }

         return false;
      }
   }
}
