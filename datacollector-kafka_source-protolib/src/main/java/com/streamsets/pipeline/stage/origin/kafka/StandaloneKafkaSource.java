package com.streamsets.pipeline.stage.origin.kafka;

import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.lineage.EndPointType;
import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.api.lineage.LineageSpecificAttribute;
import com.streamsets.pipeline.kafka.api.MessageAndOffset;
import com.streamsets.pipeline.kafka.api.MessageAndOffsetWithTimestamp;
import com.streamsets.pipeline.lib.kafka.KafkaErrors;
import java.util.Iterator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StandaloneKafkaSource extends BaseKafkaSource {
   private static final Logger LOG = LoggerFactory.getLogger(StandaloneKafkaSource.class);
   private boolean checkBatchSize = true;

   public StandaloneKafkaSource(KafkaConfigBean conf) {
      super(conf);
   }

   protected List init() {
      List issues = super.init();
      if (issues.isEmpty()) {
         if (((Source.Context)this.getContext()).isPreview()) {
            this.conf.maxWaitTime = 1000;
         }

         try {
            this.kafkaConsumer.init();
            LOG.info("Successfully initialized Kafka Consumer");
         } catch (StageException var3) {
            issues.add(((Source.Context)this.getContext()).createConfigIssue(null, null, var3.getErrorCode(), var3.getParams()));
         }
      }

      if (issues.isEmpty()) {
         LineageEvent event = ((Source.Context)this.getContext()).createLineageEvent(LineageEventType.ENTITY_READ);
         event.setSpecificAttribute(LineageSpecificAttribute.ENDPOINT_TYPE, EndPointType.KAFKA.name());
         event.setSpecificAttribute(LineageSpecificAttribute.ENTITY_NAME, this.conf.topic);
         event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, this.conf.consumerGroup);
         ((Source.Context)this.getContext()).publishLineageEvent(event);
      }

      return issues;
   }

   private String getMessageID(MessageAndOffset message) {
      return this.conf.topic + "::" + message.getPartition() + "::" + message.getOffset();
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      int recordCounter = 0;
      int batchSize = this.conf.maxBatchSize > maxBatchSize ? maxBatchSize : this.conf.maxBatchSize;
      if (!((Source.Context)this.getContext()).isPreview() && this.checkBatchSize && this.conf.maxBatchSize > maxBatchSize) {
         ((Source.Context)this.getContext()).reportError(KafkaErrors.KAFKA_78, new Object[]{maxBatchSize});
         this.checkBatchSize = false;
      }

      long startTime = System.currentTimeMillis();

      while(recordCounter < batchSize && startTime + (long)this.conf.maxWaitTime > System.currentTimeMillis()) {
         MessageAndOffset message = this.kafkaConsumer.read();
         if (message != null) {
            String messageId = this.getMessageID(message);
            List records;
            if (this.conf.timestampsEnabled && message instanceof MessageAndOffsetWithTimestamp) {
               records = this.processKafkaMessageDefault(message.getMessageKey(), String.valueOf(message.getPartition()), message.getOffset(), messageId, (byte[])message.getPayload(), ((MessageAndOffsetWithTimestamp)message).getTimestamp(), ((MessageAndOffsetWithTimestamp)message).getTimestampType());
            } else {
               records = this.processKafkaMessageDefault(message.getMessageKey(), String.valueOf(message.getPartition()), message.getOffset(), messageId, (byte[])message.getPayload());
            }

            if (((Source.Context)this.getContext()).isPreview() && recordCounter + records.size() > batchSize) {
               records = records.subList(0, batchSize - recordCounter);
            }

            Iterator var11 = records.iterator();

            while(var11.hasNext()) {
               Record record = (Record)var11.next();
               batchMaker.addRecord(record, new String[0]);
            }

            recordCounter += records.size();
         }
      }

      return lastSourceOffset;
   }

   public void destroy() {
      if (this.kafkaConsumer != null) {
         this.kafkaConsumer.destroy();
      }

      super.destroy();
   }

   public void commit(String offset) throws StageException {
      this.kafkaConsumer.commit();
   }
}
