package com.streamsets.pipeline.stage.destination.kafka;

import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.BaseTarget;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.lineage.EndPointType;
import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.api.lineage.LineageSpecificAttribute;
import com.streamsets.pipeline.kafka.api.PartitionStrategy;
import com.streamsets.pipeline.kafka.api.SdcKafkaProducer;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorException;
import com.streamsets.pipeline.lib.kafka.KafkaErrors;
import com.streamsets.pipeline.lib.kafka.exception.KafkaConnectionException;
import com.streamsets.pipeline.lib.lineage.LineageEventKeyType;
import com.streamsets.pipeline.lib.lineage.LineageEventValueType;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import com.streamsets.pipeline.stage.destination.lib.ResponseType;
import com.streamsets.pipeline.stage.destination.lib.ToOriginResponseConfig;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KafkaTarget extends BaseTarget {
   private static final Logger LOG = LoggerFactory.getLogger(KafkaTarget.class);
   private final KafkaTargetConfig conf;
   private final ToOriginResponseConfig responseConf;
   private long recordCounter = 0L;
   private SdcKafkaProducer kafkaProducer;
   private ErrorRecordHandler errorRecordHandler;
   private Set accessedTopic;

   public KafkaTarget(KafkaTargetConfig conf, ToOriginResponseConfig responseConf) {
      this.conf = conf;
      this.responseConf = responseConf;
   }

   protected List init() {
      List issues = super.init();
      boolean sendResponse = this.responseConf.sendResponseToOrigin && ResponseType.DESTINATION_RESPONSE.equals(this.responseConf.responseType);
      this.conf.init(this.getContext(), sendResponse, issues);
      this.kafkaProducer = this.conf.getKafkaProducer();
      this.errorRecordHandler = new DefaultErrorRecordHandler((Target.Context)this.getContext());
      this.accessedTopic = new HashSet();
      if (issues.isEmpty()) {
         this.publishLineageEvents();
      }

      return issues;
   }

   private void publishLineageEvents() {
      LineageEvent event = ((Target.Context)this.getContext()).createLineageEvent(LineageEventType.ENTITY_READ);
      event.setSpecificAttribute(LineageSpecificAttribute.ENDPOINT_TYPE, EndPointType.KAFKA.name());
      event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, ((Target.Context)this.getContext()).getStageInfo().getName());
      event.setSpecificAttribute(LineageSpecificAttribute.ENTITY_NAME, this.conf.connectionConfig.connection.metadataBrokerList);
      Map props = new HashMap();
      props.put(LineageEventKeyType.ASSET.getLabel(), "KAFKA");
      props.put(LineageEventKeyType.LEVEL_1.getLabel(), LineageEventValueType.NONE.getLabel());
      props.put(LineageEventKeyType.LEVEL_2.getLabel(), LineageEventValueType.NONE.getLabel());
      props.put(LineageEventKeyType.LEVEL_3.getLabel(), LineageEventValueType.NONE.getLabel());
      event.setProperties(props);
      ((Target.Context)this.getContext()).publishLineageEvent(event);
   }

   public void write(Batch batch) throws StageException {
      List responseRecords = new ArrayList();
      if (this.conf.singleMessagePerBatch) {
         this.writeOneMessagePerBatch(batch, responseRecords);
      } else {
         this.writeOneMessagePerRecord(batch, responseRecords);
      }

      if (this.responseConf.sendResponseToOrigin) {
         Iterator records;
         if (this.responseConf.responseType.equals(ResponseType.SUCCESS_RECORDS)) {
            records = batch.getRecords();

            while(records.hasNext()) {
               ((Target.Context)this.getContext()).toSourceResponse((Record)records.next());
            }
         } else {
            records = responseRecords.iterator();

            while(records.hasNext()) {
               Record record = (Record)records.next();
               ((Target.Context)this.getContext()).toSourceResponse(record);
            }
         }
      }

   }

   private void writeOneMessagePerBatch(Batch batch, List responseRecords) throws StageException {
      int count = 0;
      Map perTopic = new HashMap();
      Iterator records = batch.getRecords();

      Object partition;
      while(records.hasNext()) {
         boolean topicError = true;
         boolean partitionError = true;
         Record record = (Record)records.next();
         String topic = null;
         Object partitionKey = null;

         try {
            topic = this.conf.getTopic(record);
            topicError = false;
            partitionKey = this.conf.getPartitionKey(record, topic);
            partitionError = false;
         } catch (KafkaConnectionException var19) {
            throw var19;
         } catch (StageException var20) {
            this.errorRecordHandler.onError(new OnRecordErrorException(record, var20.getErrorCode(), var20.getParams()));
         }

         if (!topicError && !partitionError) {
            Map perPartition = (Map)perTopic.get(topic);
            if (perPartition == null) {
               perPartition = new HashMap();
               perTopic.put(topic, perPartition);
            }

            partition = (List)((Map)perPartition).get(partitionKey);
            if (partition == null) {
               partition = new ArrayList();
               ((Map)perPartition).put(partitionKey, partition);
            }

            ((List)partition).add(record);
         }
      }

      if (!perTopic.isEmpty()) {
         Iterator var24 = perTopic.entrySet().iterator();

         while(true) {
            String entryTopic;
            Map perPartition;
            do {
               if (!var24.hasNext()) {
                  return;
               }

               Map.Entry topicEntry = (Map.Entry)var24.next();
               entryTopic = (String)topicEntry.getKey();
               perPartition = (Map)topicEntry.getValue();
            } while(perPartition == null);

            this.sendLineageEventIfNeeded(entryTopic);
            Iterator var28 = perPartition.entrySet().iterator();

            while(var28.hasNext()) {
               Map.Entry entry = (Map.Entry)var28.next();
               partition = entry.getKey();
               List list = (List)entry.getValue();
               ByteArrayOutputStream baos = new ByteArrayOutputStream(1024 * list.size());
               Record currentRecord = null;

               try {
                  DataGenerator generator = this.conf.dataGeneratorFormatConfig.getDataGeneratorFactory().getGenerator(baos);

                  for(Iterator var30 = list.iterator(); var30.hasNext(); ++count) {
                     Record record = (Record)var30.next();
                     generator.write(record);
                  }

                  currentRecord = null;
                  generator.close();
                  byte[] bytes = baos.toByteArray();
                  this.kafkaProducer.enqueueMessage(entryTopic, bytes, partition);
               } catch (StageException var21) {
                  this.errorRecordHandler.onError(list, new StageException(var21.getErrorCode(), var21.getParams()));
               } catch (IOException var22) {
                  this.kafkaProducer.clearMessages();
                  String sourceId = currentRecord == null ? "<NONE>" : ((Record)currentRecord).getHeader().getSourceId();
                  this.errorRecordHandler.onError(list, new StageException(KafkaErrors.KAFKA_60, new Object[]{sourceId, batch.getSourceEntity(), batch.getSourceOffset(), partition, var22.toString(), var22}));
               }

               try {
                  responseRecords.addAll(this.kafkaProducer.write(this.getContext()));
               } catch (StageException var23) {
                  if (!var23.getErrorCode().getCode().equals(KafkaErrors.KAFKA_69.name())) {
                     throw var23;
                  }

                  List failedRecordException = (List)var23.getParams()[1];
                  Exception error = (Exception)failedRecordException.get(0);
                  this.errorRecordHandler.onError(list, new StageException(KafkaErrors.KAFKA_60, new Object[]{"<NONE>", batch.getSourceEntity(), batch.getSourceOffset(), partition, error.toString(), error}));
               }

               this.recordCounter += (long)count;
               LOG.debug("Wrote {} records in this batch.", count);
            }
         }
      }
   }

   private void writeOneMessagePerRecord(Batch batch, List responseRecords) throws StageException {
      long count = 0L;
      Iterator records = batch.getRecords();
      List recordList = new ArrayList();

      while(records.hasNext()) {
         Record record = (Record)records.next();
         recordList.add(record);

         try {
            String topic = this.conf.getTopic(record);
            Object messageKey = this.conf.getMessageKey(record);
            if (messageKey == null || messageKey.toString().isEmpty() || this.conf.partitionStrategy == PartitionStrategy.EXPRESSION) {
               messageKey = this.conf.getPartitionKey(record, topic);
            }

            Map headers = new HashMap();
            Record.Header recordHeaders = record.getHeader();
            recordHeaders.getAttributeNames().forEach((name) -> {
               headers.put(name, recordHeaders.getAttribute(name).getBytes());
            });
            this.kafkaProducer.enqueueMessage(topic, this.serializeRecord(record), messageKey, headers);
            ++count;
            this.sendLineageEventIfNeeded(topic);
         } catch (KafkaConnectionException var14) {
            throw var14;
         } catch (DataGeneratorException var15) {
            this.errorRecordHandler.onError(new OnRecordErrorException(record, KafkaErrors.KAFKA_51, new Object[]{record.getHeader().getSourceId(), var15.toString(), var15}));
         } catch (StageException var16) {
            this.errorRecordHandler.onError(new OnRecordErrorException(record, var16.getErrorCode(), var16.getParams()));
         } catch (IOException var17) {
            this.errorRecordHandler.onError(new OnRecordErrorException(record, KafkaErrors.KAFKA_51, new Object[]{record.getHeader().getSourceId(), var17.toString(), var17}));
         }
      }

      try {
         responseRecords.addAll(this.kafkaProducer.write(this.getContext()));
      } catch (StageException var13) {
         if (!var13.getErrorCode().getCode().equals(KafkaErrors.KAFKA_69.name())) {
            throw var13;
         }

         List failedRecordIndices = (List)var13.getParams()[0];
         List failedRecordExceptions = (List)var13.getParams()[1];

         for(int i = 0; i < failedRecordIndices.size(); ++i) {
            Record record = (Record)recordList.get((Integer)failedRecordIndices.get(i));
            Exception error = (Exception)failedRecordExceptions.get(i);
            this.errorRecordHandler.onError(new OnRecordErrorException(record, KafkaErrors.KAFKA_51, new Object[]{record.getHeader().getSourceId(), error.toString(), error}));
         }
      }

      this.recordCounter += count;
      LOG.debug("Wrote {} records in this batch.", count);
   }

   private Object serializeRecord(Record record) throws StageException, IOException {
      ByteArrayOutputStream baos = new ByteArrayOutputStream(1024);
      DataGenerator generator = this.conf.dataGeneratorFormatConfig.getDataGeneratorFactory().getGenerator(baos);
      generator.write(record);
      generator.close();
      return baos.toByteArray();
   }

   public void destroy() {
      LOG.info("Wrote {} number of records to Kafka Broker", this.recordCounter);
      this.conf.destroy(this.getContext());
   }

   private void sendLineageEventIfNeeded(String topic) {
      if (!this.accessedTopic.contains(topic)) {
         LineageEvent event = ((Target.Context)this.getContext()).createLineageEvent(LineageEventType.ENTITY_WRITTEN);
         event.setSpecificAttribute(LineageSpecificAttribute.ENDPOINT_TYPE, EndPointType.KAFKA.name());
         event.setSpecificAttribute(LineageSpecificAttribute.ENTITY_NAME, topic);
         if (this.conf.connectionConfig.connection.metadataBrokerList != null) {
            event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, this.conf.connectionConfig.connection.metadataBrokerList);
         } else {
            event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, "MapR Streams Origin");
         }

         ((Target.Context)this.getContext()).publishLineageEvent(event);
         this.accessedTopic.add(topic);
      }

   }
}
