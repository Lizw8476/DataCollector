package com.streamsets.pipeline.cluster;

import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ControlChannel {
   private static final Logger LOG = LoggerFactory.getLogger(ControlChannel.class);
   private final BlockingQueue producerQueue = new ArrayBlockingQueue(10);
   private final BlockingQueue consumerQueue = new ArrayBlockingQueue(10);

   public void producerComplete() {
      LOG.info("Producer complete");

      try {
         this.consumerQueue.put(new Message(ControlChannel.MessageType.PRODUCER_COMPLETE));
      } catch (InterruptedException var2) {
         LOG.info("Interrupted while queuing '{}'", ControlChannel.MessageType.PRODUCER_COMPLETE.name());
         Thread.currentThread().interrupt();
      }

   }

   public List getProducerMessages() {
      List result = new ArrayList();
      this.producerQueue.drainTo(result);
      return result;
   }

   public List getConsumerMessages() {
      List result = new ArrayList();
      this.consumerQueue.drainTo(result);
      return result;
   }

   public void consumerError(Throwable throwable) {
      LOG.trace("Consumer Error: {}", throwable, throwable);

      try {
         this.producerQueue.put(new Message(ControlChannel.MessageType.CONSUMER_ERROR, throwable));
      } catch (InterruptedException var3) {
         LOG.info("Interrupted while queuing '{}': {}", new Object[]{ControlChannel.MessageType.CONSUMER_ERROR.name(), throwable, throwable});
         Thread.currentThread().interrupt();
      }

   }

   public void producerError(Throwable throwable) {
      LOG.trace("Producer Error: {}", throwable, throwable);

      try {
         this.consumerQueue.put(new Message(ControlChannel.MessageType.PRODUCER_ERROR, throwable));
      } catch (InterruptedException var3) {
         LOG.info("Interrupted while queuing '{}': {}", new Object[]{ControlChannel.MessageType.PRODUCER_ERROR.name(), throwable, throwable});
         Thread.currentThread().interrupt();
      }

   }

   public void consumerCommit(String offset) {
      Object offsetValue = offset;
      if (offset == null) {
         offsetValue = new NullOffset();
      }

      LOG.trace("Commit Offset: '{}'", offsetValue);

      try {
         this.producerQueue.put(new Message(ControlChannel.MessageType.CONSUMER_COMMIT, offsetValue));
      } catch (InterruptedException var4) {
         LOG.info("Interrupted while queuing '{}'", ControlChannel.MessageType.CONSUMER_COMMIT.name(), offsetValue);
         Thread.currentThread().interrupt();
      }

   }

   public static class Message {
      private final MessageType type;
      private final Object payload;

      public Message(MessageType type) {
         this(type, null);
      }

      public Message(MessageType type, Object payload) {
         this.type = type;
         this.payload = payload;
         if (type.hasPayload && this.payload == null) {
            throw new IllegalStateException(Utils.format("Message type '{}' requires payload", new Object[]{type.name()}));
         }
      }

      public MessageType getType() {
         return this.type;
      }

      public Object getPayload() {
         return this.payload;
      }
   }

   public static enum MessageType {
      PRODUCER_COMPLETE(false),
      CONSUMER_ERROR(true),
      PRODUCER_ERROR(true),
      CONSUMER_COMMIT(true);

      private boolean hasPayload;

      private MessageType(boolean hasPayload) {
         this.hasPayload = hasPayload;
      }

      // $FF: synthetic method
      private static MessageType[] $values() {
         return new MessageType[]{PRODUCER_COMPLETE, CONSUMER_ERROR, PRODUCER_ERROR, CONSUMER_COMMIT};
      }
   }

   private static class NullOffset {
      private NullOffset() {
      }

      public String toString() {
         return "(null offset)";
      }

      // $FF: synthetic method
      NullOffset(Object x0) {
         this();
      }
   }
}
