package com.streamsets.pipeline.cluster;

import com.google.common.base.Throwables;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.impl.OffsetAndResult;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Producer {
   private static final Logger LOG = LoggerFactory.getLogger(Producer.class);
   private final ControlChannel controlChannel;
   private final DataChannel dataChannel;
   private volatile Throwable consumerError;
   private volatile Throwable producerError;

   public Producer(ControlChannel controlChannel, DataChannel dataChannel) {
      this.controlChannel = controlChannel;
      this.dataChannel = dataChannel;
   }

   public void complete() {
      this.controlChannel.producerComplete();
   }

   public Object put(OffsetAndResult batch) {
      if (this.consumerError != null) {
         throw new RuntimeException(Utils.format("Consumer encountered error: {}", new Object[]{this.consumerError}), this.consumerError);
      } else if (this.producerError != null) {
         throw new RuntimeException(Utils.format("Producer encountered error: {}", new Object[]{this.producerError}), this.producerError);
      } else {
         try {
            Object expectedOffset = "EMPTY_BATCH";
            if (!batch.getResult().isEmpty()) {
               expectedOffset = ((Map.Entry)batch.getResult().get(batch.getResult().size() - 1)).getKey();
            }

            Iterator var8;
            do {
               if (this.dataChannel.offer(batch, 10L, TimeUnit.MILLISECONDS)) {
                  return expectedOffset;
               }

               var8 = this.controlChannel.getProducerMessages().iterator();
            } while(!var8.hasNext());

            ControlChannel.Message controlMessage = (ControlChannel.Message)var8.next();
            switch (controlMessage.getType()) {
               case CONSUMER_ERROR:
                  Throwable throwable = (Throwable)controlMessage.getPayload();
                  this.consumerError = throwable;
                  throw new ConsumerRuntimeException(Utils.format("Consumer encountered error: {}", new Object[]{throwable}), throwable);
               default:
                  String msg = Utils.format("Illegal control message type: '{}'", new Object[]{controlMessage.getType()});
                  throw new IllegalStateException(msg);
            }
         } catch (Throwable var7) {
            this.controlChannel.producerComplete();
            if (!(var7 instanceof ConsumerRuntimeException)) {
               String msg = "Error caught in producer: " + var7;
               LOG.error(msg, var7);
               this.controlChannel.producerError(var7);
               if (this.producerError == null) {
                  this.producerError = var7;
               }
            }

            throw Throwables.propagate(var7);
         }
      }
   }

   public void waitForCommit() throws InterruptedException {
      while(true) {
         Iterator var1 = this.controlChannel.getProducerMessages().iterator();
         if (var1.hasNext()) {
            ControlChannel.Message controlMessage = (ControlChannel.Message)var1.next();
            switch (controlMessage.getType()) {
               case CONSUMER_ERROR:
                  Throwable throwable = (Throwable)controlMessage.getPayload();
                  this.consumerError = throwable;
                  throw new ConsumerRuntimeException(Utils.format("Consumer encountered error: {}", new Object[]{throwable}), throwable);
               case CONSUMER_COMMIT:
                  if (LOG.isTraceEnabled()) {
                     LOG.trace("Commit of: '{}'", controlMessage.getPayload());
                  }

                  return;
               default:
                  throw new IllegalStateException(Utils.format("Illegal control message type: '{}'", new Object[]{controlMessage.getType()}));
            }
         }

         TimeUnit.MILLISECONDS.sleep(10L);
      }
   }

   public boolean inErrorState() {
      return this.consumerError != null || this.producerError != null;
   }
}
