package com.streamsets.pipeline.stage.pubsub.lib;

import com.google.cloud.pubsub.v1.AckReplyConsumer;
import com.google.pubsub.v1.PubsubMessage;
import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.BatchMaker;
import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.parser.DataParser;
import com.streamsets.pipeline.lib.parser.DataParserException;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.lib.parser.RecoverableDataParserException;
import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MessageProcessorImpl implements MessageProcessor {
   private static final Logger LOG = LoggerFactory.getLogger(MessageProcessorImpl.class);
   private static final String MIME_GRPC = "application/grpc+proto";
   private final SynchronousQueue queue;
   private final List pendingAcks;
   private final PushSource.Context context;
   private final int batchSize;
   private final DataParserFactory parserFactory;
   private final long maxWaitTime;
   private final Clock clock;
   private final Consumer<AckReplyConsumer> reply;
   private volatile boolean stop;
   private BatchContext batchContext;
   private BatchMaker batchMaker;
   private int currentRecordCount;
   private Instant maxBatchEndTime;

   public MessageProcessorImpl(PushSource.Context context, int batchSize, long maxWaitTime, DataParserFactory parserFactory, SynchronousQueue queue) {
      this(context, batchSize, maxWaitTime, parserFactory, queue, Clock.systemUTC());
   }

   public MessageProcessorImpl(PushSource.Context context, int batchSize, long maxWaitTime, DataParserFactory parserFactory, SynchronousQueue queue, Clock clock) {
      this.pendingAcks = new LinkedList();
      this.currentRecordCount = 0;
      this.context = context;
      this.batchSize = batchSize;
      this.maxWaitTime = maxWaitTime;
      this.parserFactory = parserFactory;
      this.queue = queue;
      this.clock = clock;
      if (context.isPreview()) {
         this.reply = AckReplyConsumer::nack;
      } else {
         this.reply = AckReplyConsumer::ack;
      }

   }

   public void stop() {
      this.stop = true;
   }

   public Void call() throws Exception {
      this.batchContext = this.context.startBatch();
      this.batchMaker = this.batchContext.getBatchMaker();
      this.maxBatchEndTime = Instant.now(this.clock).plusMillis(this.maxWaitTime);
      this.currentRecordCount = 0;

      while(!this.stop) {
         Optional<MessageReplyConsumerBundle> bundle = Optional.empty();

         try {
            if (Instant.now(this.clock).isAfter(this.maxBatchEndTime) || this.currentRecordCount >= this.batchSize) {
               this.flush();
            }

            bundle = Optional.ofNullable((MessageReplyConsumerBundle)this.queue.poll(100L, TimeUnit.MILLISECONDS));
            LOG.trace("Processing received message");
            bundle.ifPresent((b) -> {
               this.parseMessage(b.getMessage());
               this.pendingAcks.add(b.getConsumer());
            });
         } catch (InterruptedException var3) {
            bundle.ifPresent((b) -> {
               b.getConsumer().nack();
            });
            Thread.currentThread().interrupt();
         }
      }

      this.flush();
      LOG.info("Record processor stopped.");
      return null;
   }

   private void flush() {
      LOG.trace("Flushing batch of size {}", this.currentRecordCount);
      this.context.processBatch(this.batchContext);
      this.pendingAcks.forEach(this.reply);
      this.pendingAcks.clear();
      this.batchContext = this.context.startBatch();
      this.batchMaker = this.batchContext.getBatchMaker();
      this.currentRecordCount = 0;
      this.maxBatchEndTime = Instant.now(this.clock).plusMillis(this.maxWaitTime);
   }

   private void parseMessage(PubsubMessage message) {
      LOG.trace("parseMessage called");

      Record r;
      try {
         DataParser parser = this.parserFactory.getParser(message.getMessageId(), message.getData().toByteArray());

         try {
            while((r = this.tryParse(parser, message)) != null) {
               setHeaders(message, r);
               this.batchMaker.addRecord(r, new String[0]);
               ++this.currentRecordCount;
            }
         } catch (Throwable var6) {
            if (parser != null) {
               try {
                  parser.close();
               } catch (Throwable var5) {
                  var6.addSuppressed(var5);
               }
            }

            throw var6;
         }

         if (parser != null) {
            parser.close();
         }
      } catch (IOException | DataParserException var7) {
         LOG.error(Errors.PUBSUB_05.getMessage(), var7.toString(), var7);
         r = this.context.createRecord(message.getMessageId(), message.getData().toByteArray(), "application/grpc+proto");
         setHeaders(message, r);
         this.context.reportError(new OnRecordErrorException(r, Errors.PUBSUB_05, new Object[]{var7.toString()}));
      }

   }

   private static void setHeaders(PubsubMessage message, Record r) {
      Record.Header header = r.getHeader();
      Map<String, String> var10000 = message.getAttributesMap();
      Objects.requireNonNull(header);
      var10000.forEach(header::setAttribute);
   }

   private Record tryParse(DataParser parser, PubsubMessage message) throws DataParserException, IOException {
      while(true) {
         try {
            return parser.parse();
         } catch (RecoverableDataParserException var5) {
            Record r = var5.getUnparsedRecord();
            setHeaders(message, r);
            LOG.error(Errors.PUBSUB_05.getMessage(), var5.toString(), var5);
            this.context.reportError(new OnRecordErrorException(r, Errors.PUBSUB_05, new Object[]{var5.toString()}));
         }
      }
   }
}
