package com.streamsets.pipeline.stage.origin.rabbitmq;

import com.rabbitmq.client.BasicProperties;
import com.rabbitmq.client.Envelope;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.OffsetCommitter;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.base.BaseSource;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.lib.rabbitmq.common.RabbitCxnManager;
import com.streamsets.pipeline.lib.rabbitmq.common.RabbitUtil;
import com.streamsets.pipeline.lib.rabbitmq.config.Errors;
import com.streamsets.pipeline.lib.rabbitmq.config.Groups;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.LinkedTransferQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.TransferQueue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RabbitSource extends BaseSource implements OffsetCommitter {
   private static final Logger LOG = LoggerFactory.getLogger(RabbitSource.class);
   private final RabbitSourceConfigBean conf;
   private final TransferQueue messages = new LinkedTransferQueue();
   private ErrorRecordHandler errorRecordHandler;
   private RabbitCxnManager rabbitCxnManager = new RabbitCxnManager();
   private StreamSetsMessageConsumer consumer;
   private DataParserFactory parserFactory;
   private String lastSourceOffset = "";
   private boolean checkBatchSize = true;

   public RabbitSource(RabbitSourceConfigBean conf) {
      this.conf = conf;
   }

   protected List init() {
      List issues = super.init();
      if (this.conf.queue.name == null || this.conf.queue.name.equals("")) {
         issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.QUEUE.name(), "conf.queue.name", Errors.RABBITMQ_10, new Object[0]));
      }

      RabbitUtil.initRabbitStage(this.getContext(), this.conf, this.conf.dataFormat, this.conf.dataFormatConfig, this.rabbitCxnManager, issues);
      if (!issues.isEmpty()) {
         return issues;
      } else {
         try {
            this.startConsuming();
            this.errorRecordHandler = new DefaultErrorRecordHandler((Source.Context)this.getContext());
            this.parserFactory = this.conf.dataFormatConfig.getParserFactory();
         } catch (IOException var4) {
            LOG.error("Rabbit MQ issue.", var4);
            String reason = var4.getCause() == null ? var4.toString() : var4.getCause().toString();
            issues.add(((Source.Context)this.getContext()).createConfigIssue(Groups.RABBITMQ.name(), "conf.uri", Errors.RABBITMQ_01, new Object[]{reason}));
         }

         return issues;
      }
   }

   public String produce(String lastSourceOffset, int maxBatchSize, BatchMaker batchMaker) throws StageException {
      if (!this.isConnected() && !this.conf.advanced.automaticRecoveryEnabled) {
         throw new StageException(Errors.RABBITMQ_05, new Object[0]);
      } else {
         long maxTime = System.currentTimeMillis() + (long)this.conf.basicConfig.maxWaitTime;
         int maxRecords = Math.min(maxBatchSize, this.conf.basicConfig.maxBatchSize);
         if (!((Source.Context)this.getContext()).isPreview() && this.checkBatchSize && this.conf.basicConfig.maxBatchSize > maxBatchSize) {
            ((Source.Context)this.getContext()).reportError(Errors.RABBITMQ_11, new Object[]{maxBatchSize});
            this.checkBatchSize = false;
         }

         int numRecords = 0;
         String nextSourceOffset = lastSourceOffset;

         while(System.currentTimeMillis() < maxTime && numRecords < maxRecords) {
            try {
               RabbitMessage message = (RabbitMessage)this.messages.poll((long)this.conf.basicConfig.maxWaitTime, TimeUnit.MILLISECONDS);
               if (message != null) {
                  String recordId = message.getEnvelope().toString();
                  List records = this.parseRabbitMessage(recordId, message.getBody());
                  Envelope envelope = message.getEnvelope();

                  for(Iterator var13 = records.iterator(); var13.hasNext(); ++numRecords) {
                     Record record = (Record)var13.next();
                     BasicProperties properties = message.getProperties();
                     Record.Header outHeader = record.getHeader();
                     if (envelope != null) {
                        this.setHeaderIfNotNull(outHeader, "deliveryTag", envelope.getDeliveryTag());
                        this.setHeaderIfNotNull(outHeader, "exchange", envelope.getExchange());
                        this.setHeaderIfNotNull(outHeader, "routingKey", envelope.getRoutingKey());
                        this.setHeaderIfNotNull(outHeader, "redelivered", envelope.isRedeliver());
                     }

                     this.setHeaderIfNotNull(outHeader, "contentType", properties.getContentType());
                     this.setHeaderIfNotNull(outHeader, "contentEncoding", properties.getContentEncoding());
                     this.setHeaderIfNotNull(outHeader, "deliveryMode", properties.getDeliveryMode());
                     this.setHeaderIfNotNull(outHeader, "priority", properties.getPriority());
                     this.setHeaderIfNotNull(outHeader, "correlationId", properties.getCorrelationId());
                     this.setHeaderIfNotNull(outHeader, "replyTo", properties.getReplyTo());
                     this.setHeaderIfNotNull(outHeader, "expiration", properties.getExpiration());
                     this.setHeaderIfNotNull(outHeader, "messageId", properties.getMessageId());
                     this.setHeaderIfNotNull(outHeader, "timestamp", properties.getTimestamp());
                     this.setHeaderIfNotNull(outHeader, "messageType", properties.getType());
                     this.setHeaderIfNotNull(outHeader, "userId", properties.getUserId());
                     this.setHeaderIfNotNull(outHeader, "appId", properties.getAppId());
                     Map inHeaders = properties.getHeaders();
                     if (inHeaders != null) {
                        Iterator var18 = inHeaders.entrySet().iterator();

                        while(var18.hasNext()) {
                           Map.Entry pair = (Map.Entry)var18.next();
                           this.setHeaderIfNotNull(outHeader, (String)pair.getKey(), pair.getValue());
                        }
                     }

                     batchMaker.addRecord(record, new String[0]);
                  }

                  if (envelope != null) {
                     nextSourceOffset = String.valueOf(envelope.getDeliveryTag());
                  } else {
                     nextSourceOffset = null;
                     LOG.warn("Message received with no envelope");
                  }
               }
            } catch (InterruptedException var20) {
               LOG.warn("Pipeline is shutting down.");
            }
         }

         return nextSourceOffset;
      }
   }

   private void setHeaderIfNotNull(Record.Header header, String key, Object val) {
      if (val != null) {
         header.setAttribute(key, convToString(val));
      }

   }

   private static String convToString(Object o) {
      if (o instanceof Date) {
         o = ((Date)o).getTime();
      }

      return String.valueOf(o);
   }

   public void commit(String offset) throws StageException {
      if (offset != null && !offset.isEmpty() && !this.lastSourceOffset.equals(offset)) {
         try {
            this.consumer.getChannel().basicAck(Long.parseLong(offset), true);
            this.lastSourceOffset = offset;
         } catch (IOException var3) {
            LOG.error("Failed to acknowledge offset: {}", offset, var3);
            throw new StageException(Errors.RABBITMQ_02, new Object[]{offset, var3.toString()});
         }
      }
   }

   public void destroy() {
      if (this.parserFactory != null) {
         this.parserFactory.destroy();
      }

      try {
         this.rabbitCxnManager.close();
      } catch (TimeoutException | IOException var2) {
         LOG.warn("Error while closing channel/connection: {}", var2.toString(), var2);
      }

      super.destroy();
   }

   private void startConsuming() throws IOException {
      this.consumer = new StreamSetsMessageConsumer(this.rabbitCxnManager.getChannel(), this.messages);
      boolean classicQueue = true;
      boolean queueTypeDeclared = this.conf.queue.properties.containsKey("x-queue-type");
      if (queueTypeDeclared) {
         LOG.trace("Queue type declared. Type is {}", this.conf.queue.properties.get("x-queue-type"));
         classicQueue = !this.conf.queue.properties.get("x-queue-type").toString().toLowerCase().equals("quorum");
      }

      this.rabbitCxnManager.getChannel().basicQos(this.conf.basicConfig.maxBatchSize, classicQueue);
      if (this.conf.consumerTag != null && !this.conf.consumerTag.isEmpty()) {
         this.rabbitCxnManager.getChannel().basicConsume(this.conf.queue.name, false, this.conf.consumerTag, this.consumer);
      } else {
         this.rabbitCxnManager.getChannel().basicConsume(this.conf.queue.name, false, this.consumer);
      }

   }

   private List parseRabbitMessage(String id, byte[] data) throws StageException {
      List records = new ArrayList();

      Record record;
      try {
         DataParser parser = this.parserFactory.getParser(id, data);

         try {
            for(record = parser.parse(); record != null; record = parser.parse()) {
               records.add(record);
            }
         } catch (Throwable var8) {
            if (parser != null) {
               try {
                  parser.close();
               } catch (Throwable var7) {
                  var8.addSuppressed(var7);
               }
            }

            throw var8;
         }

         if (parser != null) {
            parser.close();
         }
      } catch (DataParserException | IOException var9) {
         LOG.error("Failed to parse record from received message: '{}'", var9.toString(), var9);
         this.errorRecordHandler.onError(Errors.RABBITMQ_04, new Object[]{new String(data, this.parserFactory.getSettings().getCharset()), var9});
      }

      if (this.conf.produceSingleRecordPerMessage) {
         List list = new ArrayList();
         records.forEach((recordx) -> {
            list.add(recordx.get());
         });
         if (!list.isEmpty()) {
            record = (Record)records.get(0);
            record.set(Field.create(list));
            records.clear();
            records.add(record);
         }
      }

      return records;
   }

   private boolean isConnected() {
      return this.rabbitCxnManager.checkConnected();
   }

   TransferQueue getMessageQueue() {
      return this.messages;
   }

   void setDataParserFactory(DataParserFactory dataParserFactory) {
      this.parserFactory = dataParserFactory;
   }

   void setStreamSetsMessageConsumer(StreamSetsMessageConsumer consumer) {
      this.consumer = consumer;
   }
}
