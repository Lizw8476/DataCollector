package com.streamsets.pipeline.stage.destination.pulsar;

import com.google.common.base.Preconditions;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.streamsets.pipeline.api.Batch;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.api.service.dataformats.DataFormatGeneratorService;
import com.streamsets.pipeline.api.service.dataformats.DataGenerator;
import com.streamsets.pipeline.api.service.dataformats.DataGeneratorException;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.pulsar.config.PulsarErrors;
import com.streamsets.pipeline.lib.pulsar.config.PulsarSchemaProducerValues;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import org.apache.pulsar.client.api.Producer;
import org.apache.pulsar.client.api.ProducerBuilder;
import org.apache.pulsar.client.api.PulsarClient;
import org.apache.pulsar.client.api.PulsarClientException;
import org.apache.pulsar.client.api.Schema;
import org.apache.pulsar.client.api.SchemaSerializationException;
import org.apache.pulsar.client.api.TypedMessageBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PulsarMessageProducerImpl implements PulsarMessageProducer {
   private static final Logger LOG = LoggerFactory.getLogger(PulsarMessageProducerImpl.class);
   private final PulsarTargetConfig pulsarConfig;
   private final Stage.Context context;
   private final DataFormatGeneratorService dataFormatGeneratorService;
   private ELEval destinationEval;
   private ELEval messageKeyEval;
   private ErrorRecordHandler errorHandler;
   private PulsarClient pulsarClient;
   private Schema pulsarSchema;
   private Cache cachedProducers;

   public PulsarMessageProducerImpl(PulsarTargetConfig pulsarTargetConfig, Stage.Context context) {
      this.pulsarConfig = (PulsarTargetConfig)Preconditions.checkNotNull(pulsarTargetConfig);
      this.context = (Stage.Context)Preconditions.checkNotNull(context);
      this.dataFormatGeneratorService = (DataFormatGeneratorService)Preconditions.checkNotNull((DataFormatGeneratorService)context.getService(DataFormatGeneratorService.class));
   }

   public List init(Target.Context context) {
      List issues = new ArrayList(this.pulsarConfig.init(context));
      if (!issues.isEmpty()) {
         return issues;
      } else {
         this.pulsarClient = this.pulsarConfig.getClient();
         this.destinationEval = context.createELEval("destinationTopic");
         this.messageKeyEval = context.createELEval("messageKey");
         this.errorHandler = new DefaultErrorRecordHandler(context);
         this.cachedProducers = CacheBuilder.newBuilder().expireAfterAccess(15L, TimeUnit.MINUTES).removalListener((removalNotification) -> {
            this.closeProducer((Producer)removalNotification.getValue());
         }).build();
         if (this.pulsarConfig.pulsarSchemaRegistryConfig.schemaConfiguration != PulsarSchemaProducerValues.RECORD_SCHEMA) {
            this.pulsarSchema = this.pulsarConfig.pulsarSchemaRegistryConfig.getPulsarSchema();
         }

         return issues;
      }
   }

   public void put(Batch batch) throws StageException {
      if (batch != null) {
         ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
         Set usedProducers = new HashSet();
         ELVars elVars = this.context.createELVars();
         Iterator recordIterator = batch.getRecords();

         while(recordIterator.hasNext()) {
            Record currentRecord = (Record)recordIterator.next();
            RecordEL.setRecordInContext(elVars, currentRecord);
            String topic = (String)this.destinationEval.eval(elVars, this.pulsarConfig.destinationTopic, String.class);
            String messageKey = (String)this.messageKeyEval.eval(elVars, this.pulsarConfig.messageKey, String.class);
            if (this.pulsarConfig.pulsarSchemaRegistryConfig.schemaConfiguration == PulsarSchemaProducerValues.RECORD_SCHEMA) {
               this.pulsarSchema = this.pulsarConfig.pulsarSchemaRegistryConfig.getSchemaFromRecord(currentRecord);
            }

            try {
               Producer producer = (Producer)this.cachedProducers.get(topic, () -> {
                  return this.getProducerBuilderWithSchema(this.pulsarSchema).topic(topic).create();
               });
               this.sendMessage(producer, this.pulsarSchema, currentRecord, byteArrayOutputStream, messageKey, topic);
               usedProducers.add(producer);
            } catch (PulsarClientException var11) {
               this.handleError(currentRecord, new StageException(PulsarErrors.PULSAR_04, new Object[]{topic, var11.getMessage(), var11}));
            } catch (ELEvalException var12) {
               this.handleError(currentRecord, new StageException(PulsarErrors.PULSAR_02, new Object[]{var12.getMessage(), var12}));
            } catch (ExecutionException var13) {
               if (var13.getCause() instanceof PulsarClientException.IncompatibleSchemaException) {
                  StageException incompatibleSchemaException = new StageException(PulsarErrors.PULSAR_21, new Object[]{topic, var13.getMessage(), var13});
                  if (this.pulsarConfig.pulsarSchemaRegistryConfig.schemaConfiguration == PulsarSchemaProducerValues.USER_SCHEMA) {
                     throw incompatibleSchemaException;
                  }

                  this.handleError(currentRecord, incompatibleSchemaException);
               } else {
                  this.handleError(currentRecord, new StageException(PulsarErrors.PULSAR_03, new Object[]{topic, var13.getMessage(), var13}));
               }
            }
         }

         this.flushProducers(usedProducers);
      }
   }

   public void close() {
      this.pulsarConfig.destroy();
   }

   private void handleError(Record record, StageException stageException) {
      this.errorHandler.onError(new OnRecordErrorException(record, stageException.getErrorCode(), stageException.getParams()));
   }

   private void flushProducers(Set producers) {
      Iterator var2 = producers.iterator();

      while(var2.hasNext()) {
         Producer producer = (Producer)var2.next();

         try {
            producer.flush();
         } catch (PulsarClientException var5) {
            LOG.warn("Exception flushing producer '{}' for topic '{}': ", new Object[]{producer.getProducerName(), producer.getTopic(), var5});
         }
      }

   }

   private void writeDataToOutputStream(Record currentRecord, ByteArrayOutputStream stream) throws StageException {
      try {
         DataGenerator generator = this.dataFormatGeneratorService.getGenerator(stream);

         try {
            generator.write(currentRecord);
         } catch (Throwable var7) {
            if (generator != null) {
               try {
                  generator.close();
               } catch (Throwable var6) {
                  var7.addSuppressed(var6);
               }
            }

            throw var7;
         }

         if (generator != null) {
            generator.close();
         }
      } catch (DataGeneratorException var8) {
         this.handleError(currentRecord, var8);
      } catch (IOException var9) {
         throw new StageException(PulsarErrors.PULSAR_01, new Object[]{var9.getMessage(), var9});
      }

   }

   private void sendMessage(Producer producer, Schema pulsarSchema, Record currentRecord, ByteArrayOutputStream stream, String messageKey, String topic) throws PulsarClientException, StageException {
      stream.reset();
      this.writeDataToOutputStream(currentRecord, stream);

      Object payload;
      try {
         payload = pulsarSchema.decode(stream.toByteArray());
      } catch (SchemaSerializationException var9) {
         throw new StageException(PulsarErrors.PULSAR_24, new Object[]{var9.getMessage()});
      }

      TypedMessageBuilder typedMessageBuilder = producer.newMessage(pulsarSchema);
      if (this.pulsarConfig.withMessageKey) {
         typedMessageBuilder.key(messageKey);
      }

      typedMessageBuilder.value(payload);
      if (this.pulsarConfig.asyncSend) {
         typedMessageBuilder.sendAsync().exceptionally((ex) -> {
            try {
               this.handleError(currentRecord, new StageException(PulsarErrors.PULSAR_03, new Object[]{topic, ex.toString(), ex}));
            } catch (StageException var5) {
               LOG.error(PulsarErrors.PULSAR_03.getMessage(), new Object[]{topic, ex, ex});
            }

            return null;
         });
      } else {
         typedMessageBuilder.send();
      }

   }

   private ProducerBuilder getProducerBuilderWithSchema(Schema schema) {
      ProducerBuilder producerBuilder = this.pulsarClient.newProducer(schema).messageRoutingMode(this.pulsarConfig.partitionType.getMessageRoutingMode()).hashingScheme(this.pulsarConfig.hashingScheme.getHashingScheme()).compressionType(this.pulsarConfig.compressionType.getCompressionType()).blockIfQueueFull(true);
      if (this.pulsarConfig.properties != null && !this.pulsarConfig.properties.isEmpty()) {
         producerBuilder.properties(this.pulsarConfig.properties);
      }

      if (this.pulsarConfig.asyncSend) {
         producerBuilder.maxPendingMessages(this.pulsarConfig.maxPendingMessages).enableBatching(this.pulsarConfig.enableBatching).batchingMaxMessages(this.pulsarConfig.batchMaxMessages).batchingMaxPublishDelay((long)this.pulsarConfig.batchMaxPublishDelay, TimeUnit.MILLISECONDS);
      }

      return producerBuilder;
   }

   private void closeProducer(Producer producer) {
      try {
         producer.close();
      } catch (PulsarClientException var4) {
         String producerName = producer.getProducerName();
         LOG.warn("Exception when trying to remove pulsar message producer {}. Exception: ", producerName, var4);
      }

   }
}
