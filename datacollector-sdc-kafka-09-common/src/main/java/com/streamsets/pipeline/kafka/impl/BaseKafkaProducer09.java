package com.streamsets.pipeline.kafka.impl;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.kafka.api.SdcKafkaProducer;
import com.streamsets.pipeline.lib.kafka.KafkaErrors;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import org.apache.kafka.clients.producer.Producer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.errors.RecordTooLargeException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class BaseKafkaProducer09 implements SdcKafkaProducer {
   private static final Logger LOG = LoggerFactory.getLogger(BaseKafkaProducer09.class);
   protected Producer producer;
   protected final List futureList = new ArrayList();
   private final boolean sendWriteResponse;

   public BaseKafkaProducer09(boolean sendWriteResponse) {
      this.sendWriteResponse = sendWriteResponse;
   }

   public void init() throws StageException {
      this.producer = this.createKafkaProducer();
   }

   public void destroy() {
      if (this.producer != null) {
         this.producer.close();
      }

   }

   public void enqueueMessage(String topic, Object message, Object messageKey) {
      ProducerRecord e = new ProducerRecord(topic, messageKey, message);
      this.futureList.add(this.producer.send(e));
   }

   public void enqueueMessage(String topic, Object message, Object messageKey, Map headers) {
      if (headers != null && headers.size() > 0) {
         LOG.warn("Underlying Kafka client does not support Headers");
      }

      this.enqueueMessage(topic, message, messageKey);
   }

   public List write(Stage.Context context) throws StageException {
      this.producer.flush();
      List failedRecordIndices = new ArrayList();
      List failedRecordExceptions = new ArrayList();
      List responseRecords = new ArrayList();

      for(int i = 0; i < this.futureList.size(); ++i) {
         Future f = (Future)this.futureList.get(i);

         try {
            RecordMetadata recordMetadata = (RecordMetadata)f.get();
            if (this.sendWriteResponse) {
               Record record = context.createRecord("responseRecord");
               LinkedHashMap recordMetadataVal = new LinkedHashMap();
               recordMetadataVal.put("offset", Field.create(recordMetadata.offset()));
               recordMetadataVal.put("partition", Field.create(recordMetadata.partition()));
               recordMetadataVal.put("topic", Field.create(recordMetadata.topic()));
               record.set(Field.createListMap(recordMetadataVal));
               responseRecords.add(record);
            }
         } catch (ExecutionException | InterruptedException var10) {
            Throwable actualCause = var10.getCause();
            if (actualCause == null || !(actualCause instanceof RecordTooLargeException)) {
               throw this.createWriteException(var10);
            }

            failedRecordIndices.add(i);
            failedRecordExceptions.add((Exception)actualCause);
         }
      }

      this.futureList.clear();
      if (!failedRecordIndices.isEmpty()) {
         throw new StageException(KafkaErrors.KAFKA_69, new Object[]{failedRecordIndices, failedRecordExceptions});
      } else {
         return responseRecords;
      }
   }

   public void clearMessages() {
      this.futureList.clear();
   }

   public String getVersion() {
      return "0.9";
   }

   protected abstract Producer createKafkaProducer();

   protected abstract StageException createWriteException(Exception var1);
}
