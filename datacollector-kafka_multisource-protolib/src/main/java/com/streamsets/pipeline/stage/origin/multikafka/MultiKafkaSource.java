package com.streamsets.pipeline.stage.origin.multikafka;

import com.google.common.base.Throwables;
import com.streamsets.datacollector.security.kafka.KafkaKerberosUtil;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BasePushSource;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.api.lineage.EndPointType;
import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.api.lineage.LineageSpecificAttribute;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.kafka.api.SdcKafkaValidationUtil;
import com.streamsets.pipeline.kafka.api.SdcKafkaValidationUtilFactory;
import com.streamsets.pipeline.lib.kafka.KafkaErrors;
import com.streamsets.pipeline.lib.kafka.KafkaSecurityUtil;
import com.streamsets.pipeline.lib.kafka.TopicSubscriptionType;
import com.streamsets.pipeline.lib.kafka.connection.SchemaRegistrySecurityConfig;
import com.streamsets.pipeline.lib.lineage.LineageEventKeyType;
import com.streamsets.pipeline.lib.lineage.LineageEventValueType;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.stage.origin.multikafka.loader.KafkaConsumerLoader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import org.apache.commons.lang.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MultiKafkaSource extends BasePushSource {
   private static final Logger LOG = LoggerFactory.getLogger(MultiKafkaSource.class);
   private static final String MULTI_KAFKA_DATA_FORMAT_CONFIG_PREFIX = "dataFormatConfig.";
   private static final String MAX_POLL_RECORDS = "max.poll.records";
   private final MultiKafkaBeanConfig conf;
   private final AtomicBoolean shutdownCalled = new AtomicBoolean(false);
   private int batchSize;
   private DataParserFactory parserFactory;
   private ExecutorService executor;
   private KafkaKerberosUtil kafkaKerberosUtil;
   private String keytabFileName;

   public MultiKafkaSource(MultiKafkaBeanConfig conf) {
      this.conf = conf;
      this.batchSize = conf.maxBatchSize;
   }

   public List init() {
      List issues = super.init();
      this.kafkaKerberosUtil = new KafkaKerberosUtil(((PushSource.Context)this.getContext()).getConfiguration());
      Utils.checkNotNull(this.kafkaKerberosUtil, "kafkaKerberosUtil");
      this.conf.init(this.getContext(), issues);
      this.conf.dataFormatConfig.stringBuilderPoolSize = this.getNumberOfThreads();
      if (issues.isEmpty()) {
         this.conf.dataFormatConfig.init(this.getContext(), this.conf.dataFormat, Groups.KAFKA.name(), "dataFormatConfig.", issues);
      }

      SdcKafkaValidationUtil kafkaValidationUtil = SdcKafkaValidationUtilFactory.getInstance().create(false);
      KafkaSecurityUtil.addSecurityConfigs(this.conf.connectionConfig.connection.securityConfig, this.conf.kafkaOptions, this.conf.overrideConfigurations);
      if (this.conf.connectionConfig.connection.securityConfig.provideKeytab && kafkaValidationUtil.isProvideKeytabAllowed(issues, this.getContext())) {
         this.keytabFileName = this.kafkaKerberosUtil.saveUserKeytab(this.conf.connectionConfig.connection.securityConfig.userKeytab.get(), this.conf.connectionConfig.connection.securityConfig.userPrincipal, this.conf.kafkaOptions, issues, this.getContext());
      }

      this.parserFactory = this.conf.dataFormatConfig.getParserFactory();
      if (this.conf.dataFormat == DataFormat.XML && this.conf.produceSingleRecordPerMessage) {
         issues.add(((PushSource.Context)this.getContext()).createConfigIssue(Groups.KAFKA.name(), "dataFormatConfig.produceSingleRecordPerMessage", KafkaErrors.KAFKA_40, new Object[0]));
      }

      this.executor = Executors.newFixedThreadPool(this.getNumberOfThreads());
      if (issues.isEmpty()) {
         this.publishLineageEvents();
      }

      return issues;
   }

   private void publishLineageEvents() {
      LineageEvent event = ((PushSource.Context)this.getContext()).createLineageEvent(LineageEventType.ENTITY_READ);
      event.setSpecificAttribute(LineageSpecificAttribute.ENDPOINT_TYPE, EndPointType.KAFKA.name());
      event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, ((PushSource.Context)this.getContext()).getStageInfo().getName());
      event.setSpecificAttribute(LineageSpecificAttribute.ENTITY_NAME, this.conf.connectionConfig.connection.metadataBrokerList);
      Map props = new HashMap();
      props.put(LineageEventKeyType.ASSET.getLabel(), "KAFKA");
      props.put(LineageEventKeyType.LEVEL_1.getLabel(), LineageEventValueType.NONE.getLabel());
      props.put(LineageEventKeyType.LEVEL_2.getLabel(), LineageEventValueType.NONE.getLabel());
      props.put(LineageEventKeyType.LEVEL_3.getLabel(), LineageEventValueType.NONE.getLabel());
      event.setProperties(props);
      ((PushSource.Context)this.getContext()).publishLineageEvent(event);
      if (this.conf.topicSubscriptionType.equals(TopicSubscriptionType.TOPIC_LIST)) {
         Iterator var3 = this.conf.topicList.iterator();

         while(var3.hasNext()) {
            String topic = (String)var3.next();
            LineageEvent topicEvent = ((PushSource.Context)this.getContext()).createLineageEvent(LineageEventType.ENTITY_READ);
            topicEvent.setSpecificAttribute(LineageSpecificAttribute.ENDPOINT_TYPE, EndPointType.KAFKA.name());
            topicEvent.setSpecificAttribute(LineageSpecificAttribute.ENTITY_NAME, topic);
            topicEvent.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, this.conf.connectionConfig.connection.metadataBrokerList);
            ((PushSource.Context)this.getContext()).publishLineageEvent(topicEvent);
         }
      }

   }

   public int getNumberOfThreads() {
      return this.conf.numberOfThreads;
   }

   public void produce(Map lastOffsets, int maxBatchSize) {
      this.shutdownCalled.set(false);
      this.batchSize = Math.min(maxBatchSize, this.conf.maxBatchSize);
      if (!((PushSource.Context)this.getContext()).isPreview() && this.conf.maxBatchSize > maxBatchSize) {
         ((PushSource.Context)this.getContext()).reportError(KafkaErrors.KAFKA_78, new Object[]{maxBatchSize});
      }

      int numThreads = this.getNumberOfThreads();
      List futures = new ArrayList(numThreads);
      CountDownLatch startProcessingGate = new CountDownLatch(numThreads);

      for(int i = 0; i < numThreads; ++i) {
         try {
            MultiSdcKafkaConsumer consumer = this.getConsumer();
            futures.add(this.executor.submit(new KafkaMultitopicRunnable((long)i, consumer, startProcessingGate, (PushSource.Context)this.getContext(), this.parserFactory, this.conf, this.batchSize)));
         } catch (Exception var13) {
            LOG.error("Error while initializing Kafka consumer: {}", var13.toString(), var13);
            Throwables.propagateIfPossible(var13.getCause(), StageException.class);
            Throwables.propagate(var13);
         }

         startProcessingGate.countDown();
      }

      long totalMessagesProcessed = 0L;
      Iterator var8 = futures.iterator();

      while(var8.hasNext()) {
         Future future = (Future)var8.next();

         try {
            totalMessagesProcessed += (Long)future.get();
         } catch (InterruptedException var11) {
            this.shutdown();
            Thread.currentThread().interrupt();
         } catch (ExecutionException var12) {
            LOG.info("Multi kafka thread halted unexpectedly: {}", var12.getCause().getMessage(), var12);
            this.shutdown();
            Throwables.propagateIfPossible(var12.getCause(), StageException.class);
            Throwables.propagate(var12.getCause());
         }
      }

      LOG.info("Total messages consumed by all threads: {}", totalMessagesProcessed);
      this.executor.shutdown();
   }

   private MultiSdcKafkaConsumer getConsumer() {
      return KafkaConsumerLoader.createConsumer(this.getKafkaProperties(), this.getContext(), this.conf);
   }

   private Properties getKafkaProperties() {
      Properties props = new Properties();
      props.setProperty("bootstrap.servers", this.conf.connectionConfig.connection.metadataBrokerList);
      props.setProperty("group.id", this.conf.consumerGroup);
      props.setProperty("max.poll.records", String.valueOf(this.batchSize));
      props.setProperty("key.deserializer", this.conf.keyDeserializer.getKeyClass());
      props.setProperty("value.deserializer", this.conf.valueDeserializer.getValueClass());
      props.setProperty("schema.registry.url", StringUtils.join(this.conf.dataFormatConfig.schemaRegistryUrls, ","));
      if (this.conf.dataFormatConfig.schemaRegistrySecurityConfig != null) {
         SchemaRegistrySecurityConfig var10000 = this.conf.dataFormatConfig.schemaRegistrySecurityConfig;
         Objects.requireNonNull(props);
         var10000.putInto(props::put);
      }

      String userInfo = this.conf.dataFormatConfig.basicAuth.get();
      if (!userInfo.isEmpty()) {
         props.put("basic.auth.credentials.source", "USER_INFO");
         props.put("basic.auth.user.info", userInfo);
      }

      props.setProperty("enable.auto.commit", "false");
      if (this.conf.topicSubscriptionType.equals(TopicSubscriptionType.PATTERN)) {
         props.setProperty("metadata.max.age.ms", String.valueOf(this.conf.metadataMaxAgeMS));
      }

      if (((PushSource.Context)this.getContext()).isPreview()) {
         props.setProperty("auto.offset.reset", "earliest");
      }

      props.putAll(this.conf.kafkaOptions);
      return props;
   }

   public void await() throws InterruptedException {
      if (this.executor != null) {
         this.executor.awaitTermination(30L, TimeUnit.SECONDS);
      }

   }

   public boolean isRunning() {
      if (this.executor == null) {
         return false;
      } else {
         return !this.executor.isShutdown() && !this.executor.isTerminated();
      }
   }

   public void destroy() {
      super.destroy();
      if (this.parserFactory != null) {
         this.parserFactory.destroy();
      }

      this.kafkaKerberosUtil.deleteUserKeytabIfExists(this.keytabFileName, this.getContext());
      this.executor.shutdownNow();
   }

   private void shutdown() {
      if (!this.shutdownCalled.getAndSet(true)) {
         this.executor.shutdownNow();
      }

   }
}
