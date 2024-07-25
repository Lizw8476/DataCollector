package com.streamsets.pipeline.stage.origin.cdc.maprdb;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ToErrorContext;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.BasePushSource;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.stage.common.DefaultErrorRecordHandler;
import com.streamsets.pipeline.stage.common.ErrorRecordHandler;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.ojai.FieldPath;
import org.ojai.KeyValue;
import org.ojai.Value;
import org.ojai.store.cdc.ChangeDataRecord;
import org.ojai.store.cdc.ChangeDataRecordType;
import org.ojai.store.cdc.ChangeNode;
import org.ojai.store.cdc.ChangeOp;
import org.ojai.types.ODate;
import org.ojai.types.OInterval;
import org.ojai.types.OTime;
import org.ojai.types.OTimestamp;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MapRDBCDCSource extends BasePushSource {
   private static final Logger LOG = LoggerFactory.getLogger(MapRDBCDCSource.class);
   private static final String MAPR_FIELD_PATH = "mapr.field.path";
   private static final String MAPR_TABLE_NAME = "mapr.table.name";
   private static final String MAPR_OP_TIMESTAMP = "mapr.op.timestamp";
   private static final String MAPR_SERVER_TIMESTAMP = "mapr.server.timestamp";
   private MapRDBCDCBeanConfig conf;
   private ErrorRecordHandler errorRecordHandler;
   private AtomicBoolean shutdownCalled = new AtomicBoolean(false);
   private int batchSize;
   private MapRDBCDCKafkaConsumerFactory consumerFactory;
   private ExecutorService executor;

   public MapRDBCDCSource(MapRDBCDCBeanConfig conf, MapRDBCDCKafkaConsumerFactory consumerFactory) {
      this.conf = conf;
      this.batchSize = conf.maxBatchSize;
      this.consumerFactory = consumerFactory;
   }

   protected List init() {
      List issues = super.init();
      this.errorRecordHandler = new DefaultErrorRecordHandler(this.getContext(), (ToErrorContext)this.getContext());
      this.executor = Executors.newFixedThreadPool(this.getNumberOfThreads());
      return issues;
   }

   public int getNumberOfThreads() {
      return this.conf.numberOfThreads;
   }

   public void produce(Map lastOffsets, int maxBatchSize) throws StageException {
      this.shutdownCalled.set(false);
      this.batchSize = Math.min(maxBatchSize, this.conf.maxBatchSize);
      int numThreads = this.getNumberOfThreads();
      List topicList = new ArrayList(this.conf.topicTableList.keySet());
      List futures = new ArrayList(numThreads);
      CountDownLatch startProcessingGate = new CountDownLatch(numThreads);

      for(int i = 0; i < numThreads; ++i) {
         try {
            futures.add(this.executor.submit(new MapRDBCDCCallable((long)i, topicList, this.consumerFactory.create(this.getKafkaProperties()), startProcessingGate)));
         } catch (Exception var14) {
            LOG.error("", var14);
         }

         startProcessingGate.countDown();
      }

      long totalMessagesProcessed = 0L;
      Iterator var9 = futures.iterator();

      while(var9.hasNext()) {
         Future future = (Future)var9.next();

         try {
            totalMessagesProcessed += (Long)future.get();
         } catch (InterruptedException var12) {
            this.shutdown();
            Thread.currentThread().interrupt();
         } catch (ExecutionException var13) {
            LOG.info("MapRDBCDC kafka thread halted unexpectedly: {}", future, var13.getCause().getMessage());
            this.shutdown();
            throw (StageException)var13.getCause();
         }
      }

      LOG.info("Total messages consumed by all threads: {}", totalMessagesProcessed);
      this.executor.shutdown();
   }

   private Properties getKafkaProperties() {
      Properties props = new Properties();
      props.putAll(this.conf.streamsOptions);
      props.setProperty("group.id", this.conf.consumerGroup);
      props.setProperty("max.poll.records", String.valueOf(this.batchSize));
      props.setProperty("enable.auto.commit", Boolean.toString(!((PushSource.Context)this.getContext()).isPreview()));
      props.setProperty("auto.commit.interval.ms", "1000");
      props.setProperty("key.deserializer", "org.apache.kafka.common.serialization.ByteArrayDeserializer");
      props.setProperty("value.deserializer", "com.mapr.db.cdc.ChangeDataRecordDeserializer");
      return props;
   }

   public void setKafkaConsumerFactory(MapRDBCDCKafkaConsumerFactory consumerFactory) {
      this.consumerFactory = consumerFactory;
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
      this.executor.shutdownNow();
      super.destroy();
   }

   private void shutdown() {
      if (!this.shutdownCalled.getAndSet(true)) {
         this.executor.shutdownNow();
      }

   }

   private Field generateField(Value value) {
      switch (value.getType()) {
         case INT:
            return Field.create(value.getInt());
         case LONG:
            return Field.create(value.getLong());
         case SHORT:
            return Field.create(value.getShort());
         case BOOLEAN:
            return Field.create(value.getBoolean());
         case DECIMAL:
            return Field.create(value.getDecimal());
         case BYTE:
            return Field.create(value.getByte());
         case DATE:
            return Field.createDate(value.getDate().toDate());
         case FLOAT:
            return Field.create(value.getFloat());
         case DOUBLE:
            return Field.create(value.getDouble());
         case STRING:
            return Field.create(value.getString());
         case MAP:
            return Field.create((Map)value.getMap().entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, this::generateField)));
         case TIME:
            return Field.createTime(value.getTime().toDate());
         case ARRAY:
            return Field.create((List)value.getList().stream().map(this::generateField).collect(Collectors.toList()));
         case BINARY:
            return Field.create(value.getBinary().array());
         case TIMESTAMP:
            return Field.createDatetime(value.getTimestamp().toDate());
         case INTERVAL:
            return Field.create(value.getInterval().getTimeInMillis());
         default:
            throw new IllegalArgumentException("Unsupported type " + value.getType().toString());
      }
   }

   private Field generateNullField(ChangeNode node) {
      return node == null ? Field.create(Type.STRING, null) : this.generateNullField(node.getType());
   }

   private Field generateNullField(Value value) {
      return value == null ? Field.create(Type.STRING, null) : this.generateNullField(value.getType());
   }

   private Field generateNullField(Value.Type type) {
      if (type == null) {
         return Field.create(Type.STRING, null);
      } else {
         switch (type) {
            case INT:
               return Field.create(Type.INTEGER, null);
            case LONG:
               return Field.create(Type.LONG, null);
            case SHORT:
               return Field.create(Type.SHORT, null);
            case BOOLEAN:
               return Field.create(Type.BOOLEAN, null);
            case DECIMAL:
               return Field.create(Type.DECIMAL, null);
            case BYTE:
               return Field.create(Type.BYTE, null);
            case DATE:
               return Field.create(Type.DATE, null);
            case FLOAT:
               return Field.create(Type.FLOAT, null);
            case DOUBLE:
               return Field.create(Type.DOUBLE, null);
            case STRING:
               return Field.create(Type.STRING, null);
            case MAP:
               return Field.create(Type.MAP, null);
            case TIME:
               return Field.create(Type.TIME, null);
            case ARRAY:
               return Field.create(Type.LIST, null);
            case BINARY:
               return Field.create(Type.BYTE_ARRAY, null);
            case TIMESTAMP:
               return Field.create(Type.DATETIME, null);
            case INTERVAL:
               return Field.create(Type.LONG, null);
            default:
               throw new IllegalArgumentException("Unsupported node type " + type.toString());
         }
      }
   }

   private Field generateField(Object value) {
      if (value instanceof Integer) {
         return Field.create((Integer)value);
      } else if (value instanceof List) {
         return Field.create((List)((List)value).stream().map(this::generateField).collect(Collectors.toList()));
      } else if (value instanceof byte[]) {
         return Field.create((byte[])value);
      } else if (value instanceof ByteBuffer) {
         return Field.create(((ByteBuffer)value).array());
      } else if (value instanceof Long) {
         return Field.create((Long)value);
      } else if (value instanceof Short) {
         return Field.create((Short)value);
      } else if (value instanceof Boolean) {
         return Field.create((Boolean)value);
      } else if (value instanceof BigDecimal) {
         return Field.create((BigDecimal)value);
      } else if (value instanceof Byte) {
         return Field.create((Byte)value);
      } else if (value instanceof Float) {
         return Field.create((Float)value);
      } else if (value instanceof Double) {
         return Field.create((Double)value);
      } else if (value instanceof String) {
         return Field.create((String)value);
      } else if (value instanceof OTime) {
         return Field.createTime(((OTime)value).toDate());
      } else if (value instanceof ODate) {
         return Field.createDate(((ODate)value).toDate());
      } else if (value instanceof OTimestamp) {
         return Field.createDatetime(((OTimestamp)value).toDate());
      } else if (value instanceof OInterval) {
         return Field.create(((OInterval)value).getTimeInMillis());
      } else if (value instanceof Map.Entry) {
         return this.generateField(((Map.Entry)value).getValue());
      } else if (value instanceof Map) {
         return Field.create((Map)((Map)value).entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, this::generateField)));
      } else {
         throw new IllegalArgumentException("Unsupported type " + value.getClass().toString());
      }
   }

   public class MapRDBCDCCallable implements Callable {
      private Consumer consumer;
      private final long threadID;
      private final List topicList;
      private final CountDownLatch startProcessingGate;

      public MapRDBCDCCallable(long threadID, List topicList, Consumer consumer, CountDownLatch startProcessingGate) {
         Thread.currentThread().setName("maprKafkaConsumerThread-" + threadID);
         MapRDBCDCSource.LOG.trace("MapRDBCDC thread {} begin", Thread.currentThread().getName());
         this.consumer = consumer;
         this.threadID = threadID;
         this.topicList = topicList;
         this.startProcessingGate = startProcessingGate;
      }

      public Long call() throws Exception {
         MapRDBCDCSource.LOG.trace("Starting poll loop in thread {}", Thread.currentThread().getName());
         long messagesProcessed = 0L;
         this.startProcessingGate.await();

         try {
            this.consumer.subscribe(this.topicList);

            while(!((PushSource.Context)MapRDBCDCSource.this.getContext()).isStopped()) {
               BatchContext batchContext = ((PushSource.Context)MapRDBCDCSource.this.getContext()).startBatch();
               ConsumerRecords messages = this.consumer.poll((long)MapRDBCDCSource.this.conf.batchWaitTime);
               Iterator var5 = messages.iterator();

               while(var5.hasNext()) {
                  ConsumerRecord message = (ConsumerRecord)var5.next();
                  Map attributes = new HashMap();
                  attributes.put("topic", message.topic());
                  attributes.put("partition", String.valueOf(message.partition()));
                  attributes.put("offset", String.valueOf(message.offset()));
                  attributes.put("mapr.table.name", (String)MapRDBCDCSource.this.conf.topicTableList.get(message.topic()));
                  this.iterateNode((ChangeDataRecord)message.value(), batchContext.getBatchMaker(), attributes);
               }

               ((PushSource.Context)MapRDBCDCSource.this.getContext()).processBatch(batchContext);
               messagesProcessed += (long)messages.count();
               MapRDBCDCSource.LOG.info("MapRDBCDC thread {} finished processing {} messages", this.threadID, messages.count());
            }
         } catch (OnRecordErrorException var12) {
            MapRDBCDCSource.LOG.debug("Encountered record error ");
            MapRDBCDCSource.this.errorRecordHandler.onError(var12);
         } catch (Exception var13) {
            MapRDBCDCSource.LOG.error("Encountered error in MapRDBCDC thread {} during read: ", this.threadID, var13);
            this.handleException(MaprDBCDCErrors.MAPRDB_03, var13.getMessage(), var13);
         } finally {
            this.consumer.unsubscribe();
            this.consumer.close();
         }

         MapRDBCDCSource.LOG.info("MapRDBCDC kafka thread {} consumed {} messages", this.threadID, messagesProcessed);
         return messagesProcessed;
      }

      private void iterateNode(ChangeDataRecord changeRecord, BatchMaker batchMaker, Map attributes) throws StageException {
         switch (changeRecord.getType()) {
            case RECORD_INSERT:
            case RECORD_UPDATE:
               Record recordx;
               for(Iterator var11 = changeRecord.iterator(); var11.hasNext(); batchMaker.addRecord(recordx, new String[0])) {
                  KeyValue entry = (KeyValue)var11.next();
                  String fieldPath = ((FieldPath)entry.getKey()).asPathString();
                  ChangeNode node = (ChangeNode)entry.getValue();
                  recordx = ((PushSource.Context)MapRDBCDCSource.this.getContext()).createRecord(this.getMessageId(attributes));
                  Record.Header recordHeaderx = recordx.getHeader();
                  attributes.forEach((k, v) -> {
                     recordHeaderx.setAttribute(k, v);
                  });
                  recordHeaderx.setAttribute("mapr.op.timestamp", String.valueOf(node.getOpTimestamp()));
                  recordHeaderx.setAttribute("mapr.server.timestamp", String.valueOf(node.getServerTimestamp()));
                  HashMap fields;
                  if (changeRecord.getType() == ChangeDataRecordType.RECORD_INSERT || changeRecord.getType() == ChangeDataRecordType.RECORD_UPDATE && node.getOp() != ChangeOp.NULL && node.getOp() != ChangeOp.DELETE && node.getOp() != ChangeOp.DELETE_EXACT) {
                     if (node.getValue() == null) {
                        fields = new HashMap();
                        fields.put(fieldPath, MapRDBCDCSource.this.generateNullField(node));
                        recordx.set(Field.create(fields));
                     } else if (node.getValue().getObject() == null) {
                        fields = new HashMap();
                        fields.put(fieldPath, MapRDBCDCSource.this.generateNullField(node.getValue()));
                        recordx.set(Field.create(fields));
                     } else if (node.getType() == org.ojai.Value.Type.MAP) {
                        recordx.set(Field.create((Map)node.getMap().entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey, (e) -> {
                           return e.getValue() == null ? MapRDBCDCSource.this.generateNullField(null) : MapRDBCDCSource.this.generateField(e.getValue());
                        }))));
                     } else {
                        fields = new HashMap();
                        fields.put(fieldPath, MapRDBCDCSource.this.generateField(node.getValue()));
                        recordx.set(Field.create(fields));
                     }
                  } else {
                     fields = new HashMap();
                     fields.put(fieldPath, MapRDBCDCSource.this.generateNullField(node));
                     recordx.set(Field.create(fields));
                  }

                  this.setId(recordx, changeRecord.getId());
                  if (fieldPath != null && !fieldPath.equals("")) {
                     recordHeaderx.setAttribute("sdc.operation.type", String.valueOf(MaprDBCDCOperationType.UPDATE.code));
                     recordHeaderx.setAttribute("mapr.field.path", fieldPath);
                  } else {
                     recordHeaderx.setAttribute("sdc.operation.type", String.valueOf(MaprDBCDCOperationType.INSERT.code));
                  }
               }

               return;
            case RECORD_DELETE:
               Record record = ((PushSource.Context)MapRDBCDCSource.this.getContext()).createRecord(this.getMessageId(attributes));
               Record.Header recordHeader = record.getHeader();
               attributes.forEach((k, v) -> {
                  recordHeader.setAttribute(k, v);
               });
               HashMap root = new HashMap();
               record.set(Field.create(root));
               this.setId(record, changeRecord.getId());
               recordHeader.setAttribute("sdc.operation.type", String.valueOf(MaprDBCDCOperationType.DELETE.code));
               batchMaker.addRecord(record, new String[0]);
         }

      }

      private String getMessageId(Map attributes) {
         String topic = (String)attributes.get("topic");
         String partition = (String)attributes.get("partition");
         String offset = (String)attributes.get("offset");
         return topic + "::" + partition + "::" + offset;
      }

      private void setId(Record record, Value id) throws StageException {
         if (id.getType() == org.ojai.Value.Type.STRING) {
            record.set("/_id", Field.create(id.getString()));
         } else {
            if (id.getType() != org.ojai.Value.Type.BINARY) {
               throw new OnRecordErrorException(record, MaprDBCDCErrors.MAPRDB_04, new Object[]{id.getType().name()});
            }

            record.set("/_id", Field.create(id.getBinary().array()));
         }

      }

      private void handleException(MaprDBCDCErrors error, Object... args) throws StageException {
         MapRDBCDCSource.this.shutdown();
         throw new StageException(error, args);
      }
   }
}
