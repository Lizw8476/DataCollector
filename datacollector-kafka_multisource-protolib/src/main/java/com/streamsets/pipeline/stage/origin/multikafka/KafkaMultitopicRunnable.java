package com.streamsets.pipeline.stage.origin.multikafka;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.DeliveryGuarantee;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.kafka.KafkaErrors;
import com.streamsets.pipeline.lib.kafka.MessageKeyUtil;
import com.streamsets.pipeline.lib.kafka.TopicSubscriptionType;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.regex.Pattern;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.TopicPartition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KafkaMultitopicRunnable implements Callable {
   private static final Logger LOG = LoggerFactory.getLogger(KafkaMultitopicRunnable.class);
   private static final long MIN_CONSUMER_POLLING_INTERVAL_MS = 100L;
   private final MultiSdcKafkaConsumer consumer;
   private final long threadID;
   private final CountDownLatch startProcessingGate;
   private final PushSource.Context context;
   private final DataParserFactory parserFactory;
   private final MultiKafkaBeanConfig conf;
   private final int batchSize;
   private List records;
   private long startTime;
   Map offsetsMap;
   BatchContext batchContext = null;
   CountingDefaultErrorRecordHandler errorRecordHandler = null;
   long messagesProcessed = 0L;
   long recordsProcessed = 0L;

   public KafkaMultitopicRunnable(long threadID, MultiSdcKafkaConsumer consumer, CountDownLatch startProcessingGate, PushSource.Context context, DataParserFactory parserFactory, MultiKafkaBeanConfig conf, int batchSize) {
      this.consumer = consumer;
      this.threadID = threadID;
      this.startProcessingGate = startProcessingGate;
      this.context = context;
      this.parserFactory = parserFactory;
      this.conf = conf;
      this.batchSize = batchSize;
      this.offsetsMap = new HashMap();
   }

   public Long call() throws Exception {
      Thread.currentThread().setName("kafkaConsumerThread-" + this.threadID);
      LOG.debug("Thread {} waiting on other consumer threads to start up", Thread.currentThread().getName());
      this.startProcessingGate.await();
      LOG.debug("Starting poll loop in thread: {}", Thread.currentThread().getName());
      LOG.info("Minimum Kafka consumer Poll interval is set to: {}", 100L);

      try {
         if (this.conf.topicSubscriptionType.equals(TopicSubscriptionType.TOPIC_LIST)) {
            this.consumer.subscribe(this.conf.topicList);
         } else if (this.conf.topicSubscriptionType.equals(TopicSubscriptionType.PATTERN)) {
            this.consumer.subscribe(Pattern.compile(this.conf.topicPattern));
         }

         this.records = new ArrayList();
         this.startTime = System.currentTimeMillis();
         this.batchContext = this.getContext().startBatch();
         this.errorRecordHandler = new CountingDefaultErrorRecordHandler(this.getContext(), this.batchContext);

         while(!this.getContext().isStopped() && !Thread.interrupted()) {
            this.processKafkaMessages(this.consumer.poll(this.calculatePollInterval()));
         }

         if (!this.records.isEmpty()) {
            LOG.info("Messages exhausted, sending extra records");
            this.commitCurrentBatchAndStartANewOne();
         }
      } catch (Exception var5) {
         LOG.error("Encountered error in multi kafka thread {} during read {}", new Object[]{this.threadID, var5.getMessage(), var5});
         throw new StageException(KafkaErrors.KAFKA_29, new Object[]{var5});
      } finally {
         this.consumer.unsubscribe();
         this.consumer.close();
      }

      LOG.info("multi kafka thread {} consumed {} messages into {} records.", new Object[]{this.threadID, this.messagesProcessed, this.recordsProcessed});
      return this.messagesProcessed;
   }

   private void processKafkaMessages(ConsumerRecords messages) {
      if (!messages.isEmpty()) {
         LOG.info("Received {} messages from Kafka", Collections.singletonList(messages).size());
         Iterator var2 = messages.iterator();

         while(true) {
            do {
               if (!var2.hasNext()) {
                  this.messagesProcessed += (long)messages.count();
                  if (this.errorRecordHandler.getErrorRecordCount() > 0) {
                     LOG.info("The Kafka message contains only error records, sending them");
                     this.commitCurrentBatchAndStartANewOne();
                  }

                  return;
               }

               ConsumerRecord message = (ConsumerRecord)var2.next();
               this.records.addAll(this.createRecord(message));
            } while(this.records.size() < this.batchSize && !this.isBatchExpired(this.startTime));

            this.commitCurrentBatchAndStartANewOne();
         }
      } else if (this.isBatchExpired(this.startTime) && !this.records.isEmpty()) {
         this.commitCurrentBatchAndStartANewOne();
      }

   }

   private void commitCurrentBatchAndStartANewOne() {
      LOG.info("Record or time limit reached, restarting batch");
      List var10000 = this.records;
      BatchMaker var10001 = this.batchContext.getBatchMaker();
      Objects.requireNonNull(var10001);
      var10000.forEach((x$0) -> {
         var10001.addRecord(x$0, new String[0]);
      });
      this.recordsProcessed += (long)this.records.size();
      LOG.info("Committing and processing batch");
      if (!this.getContext().isPreview() && this.getContext().getDeliveryGuarantee() == DeliveryGuarantee.AT_MOST_ONCE) {
         this.consumer.commitSync(this.offsetsMap);
         this.offsetsMap.clear();
      }

      boolean batchSuccessful = this.getContext().processBatch(this.batchContext);
      if (!this.getContext().isPreview() && batchSuccessful && this.getContext().getDeliveryGuarantee() == DeliveryGuarantee.AT_LEAST_ONCE) {
         this.consumer.commitSync(this.offsetsMap);
         this.offsetsMap.clear();
      }

      this.records.clear();
      this.startTime = System.currentTimeMillis();
      this.batchContext = this.getContext().startBatch();
      this.errorRecordHandler = new CountingDefaultErrorRecordHandler(this.getContext(), this.batchContext);
   }

   private long calculatePollInterval() {
      return Math.max(100L, (long)this.conf.batchWaitTime - (System.currentTimeMillis() - this.startTime));
   }

   private boolean isBatchExpired(long startTime) {
      return System.currentTimeMillis() - startTime >= (long)this.conf.batchWaitTime;
   }

   private List createRecord(ConsumerRecord message) {
      String topic = message.topic();
      int partition = message.partition();
      long offset = message.offset();
      byte[] payload = (byte[])message.value();
      Object messageKey = message.key();
      Utils.checkNotNull(this.parserFactory, "Initialization failed");
      String messageId = getMessageId(topic, partition, offset);
      List listOfParsedRecords = new ArrayList();
      if (payload == null) {
         Record record = this.getContext().createRecord(messageId);
         record.set(Field.create(messageKey.toString()));
         record.getHeader().setAttribute("topic", topic);
         record.getHeader().setAttribute("partition", String.valueOf(partition));
         record.getHeader().setAttribute("offset", String.valueOf(offset));
         this.consumer.addHeaders(record, message);
         this.errorRecordHandler.onError(new OnRecordErrorException(record, KafkaErrors.KAFKA_74, new Object[]{messageId}));
      } else {
         Record parsedRecord;
         try {
            DataParser parser = this.parserFactory.getParser(messageId, payload);

            try {
               for(parsedRecord = parser.parse(); parsedRecord != null; parsedRecord = parser.parse()) {
                  parsedRecord.getHeader().setAttribute("topic", topic);
                  parsedRecord.getHeader().setAttribute("partition", String.valueOf(partition));
                  parsedRecord.getHeader().setAttribute("offset", String.valueOf(offset));
                  this.consumer.addHeaders(parsedRecord, message);
                  if (this.conf.timestampsEnabled) {
                     this.addTimestampHeaders(message, parsedRecord);
                  }

                  this.handleMessageKey(messageKey, parsedRecord, partition, offset);
                  listOfParsedRecords.add(parsedRecord);
               }
            } catch (Throwable var14) {
               if (parser != null) {
                  try {
                     parser.close();
                  } catch (Throwable var13) {
                     var14.addSuppressed(var13);
                  }
               }

               throw var14;
            }

            if (parser != null) {
               parser.close();
            }
         } catch (IOException | DataParserException var15) {
            parsedRecord = this.getContext().createRecord(messageId);
            parsedRecord.set(Field.create(payload));
            String exMessage = var15.toString();
            if (var15.getClass().toString().equals("class com.fasterxml.jackson.core.JsonParseException")) {
               exMessage = "Cannot parse JSON from record";
            }

            this.errorRecordHandler.onError(new OnRecordErrorException(parsedRecord, KafkaErrors.KAFKA_37, new Object[]{messageId, exMessage, var15}));
         }

         this.offsetsMap.put(new TopicPartition(topic, partition), new OffsetAndMetadata(offset + 1L));
         if (this.conf.produceSingleRecordPerMessage && !listOfParsedRecords.isEmpty()) {
            List list = new ArrayList();
            listOfParsedRecords.forEach((recordx) -> {
               list.add(recordx.get());
            });
            parsedRecord = (Record)listOfParsedRecords.get(0);
            parsedRecord.set(Field.create(list));
            listOfParsedRecords.clear();
            listOfParsedRecords.add(parsedRecord);
         }
      }

      return listOfParsedRecords;
   }

   private void addTimestampHeaders(ConsumerRecord message, Record parsedRecord) {
      long timestamp;
      String timestampType;
      try {
         timestamp = message.timestamp();
         timestampType = message.timestampType().name;
      } catch (NoSuchMethodError var7) {
         LOG.debug("Kafka does not support timestamp in this version, skipping");
         timestamp = -1L;
         timestampType = "";
      }

      parsedRecord.getHeader().setAttribute("timestamp", String.valueOf(timestamp));
      parsedRecord.getHeader().setAttribute("timestampType", timestampType);
   }

   private void handleMessageKey(Object messageKey, Record record, int partition, long offset) {
      try {
         MessageKeyUtil.handleMessageKey(messageKey, this.conf.keyCaptureMode, record, this.conf.keyCaptureField, this.conf.keyCaptureAttribute);
      } catch (Exception var7) {
         throw new OnRecordErrorException(record, KafkaErrors.KAFKA_201, new Object[]{partition, offset, var7.getMessage(), var7});
      }
   }

   private PushSource.Context getContext() {
      return this.context;
   }

   private static String getMessageId(String topic, int partition, long offset) {
      return topic + "::" + partition + "::" + offset;
   }
}
