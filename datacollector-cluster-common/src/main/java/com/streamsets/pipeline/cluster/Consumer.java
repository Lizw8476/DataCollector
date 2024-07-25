package com.streamsets.pipeline.cluster;

import com.google.common.base.Throwables;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.impl.OffsetAndResult;
import java.util.Iterator;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Consumer {
   private static final Logger LOG = LoggerFactory.getLogger(Consumer.class);
   private final ControlChannel controlChannel;
   private final DataChannel dataChannel;
   private boolean running;
   private boolean batchCommitted;
   private volatile Throwable producerError;
   private volatile Throwable consumerError;
   private String lastCommittedOffset;

   public Consumer(ControlChannel controlChannel, DataChannel dataChannel) {
      this.controlChannel = controlChannel;
      this.dataChannel = dataChannel;
      this.running = true;
      this.batchCommitted = true;
      this.lastCommittedOffset = "";
   }

   public OffsetAndResult take() {
      if (this.producerError != null) {
         throw new RuntimeException(Utils.format("Producer encountered error: {}", new Object[]{this.producerError}), this.producerError);
      } else if (this.consumerError != null) {
         throw new RuntimeException(Utils.format("Consumer encountered error: {}", new Object[]{this.consumerError}), this.consumerError);
      } else {
         try {
            Utils.checkState(this.batchCommitted, "Cannot take messages when last batch is uncommitted");

            OffsetAndResult batch;
            do {
               if (!this.running) {
                  LOG.trace("Returning null");
                  return null;
               }

               Iterator var1 = this.controlChannel.getConsumerMessages().iterator();

               while(var1.hasNext()) {
                  ControlChannel.Message controlMessage = (ControlChannel.Message)var1.next();
                  switch (controlMessage.getType()) {
                     case PRODUCER_COMPLETE:
                        this.running = false;
                        break;
                     case PRODUCER_ERROR:
                        this.running = false;
                        Throwable throwable = (Throwable)controlMessage.getPayload();
                        this.producerError = throwable;
                        throw new ProducerRuntimeException(Utils.format("Producer encountered error: {}", new Object[]{throwable}), throwable);
                     default:
                        String msg = Utils.format("Illegal control message type: '{}'", new Object[]{controlMessage.getType()});
                        throw new IllegalStateException(msg);
                  }
               }

               batch = this.dataChannel.take(10L, TimeUnit.MILLISECONDS);
               LOG.trace("Received batch: {}", batch);
            } while(batch == null);

            this.batchCommitted = false;
            return batch;
         } catch (Throwable var5) {
            if (!(var5 instanceof ProducerRuntimeException)) {
               String msg = "Error caught in consumer: " + var5;
               LOG.error(msg, var5);
               this.error(var5);
            }

            throw Throwables.propagate(var5);
         }
      }
   }

   public void commit(String offset) {
      this.batchCommitted = true;
      LOG.trace("Last committed offset '{}', attempting to commit '{}'", this.lastCommittedOffset, offset);
      Utils.checkState(null != this.lastCommittedOffset, "Last committed offset cannot be null");
      this.controlChannel.consumerCommit(offset);
      this.lastCommittedOffset = offset;
   }

   public void error(Throwable throwable) {
      if (this.consumerError == null) {
         this.consumerError = throwable;
         this.controlChannel.consumerError(throwable);
      }

   }

   public boolean inErrorState() {
      return this.consumerError != null || this.producerError != null;
   }
}
