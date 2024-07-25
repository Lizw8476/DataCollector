package com.streamsets.pipeline.kafka.api;

public class MessageAndOffsetWithTimestamp extends MessageAndOffset {
   private final long timestamp;
   private final String timestampType;

   public MessageAndOffsetWithTimestamp(Object messageKey, Object payload, long offset, int partition, long timestamp, String timestampType) {
      super(messageKey, payload, offset, partition);
      this.timestamp = timestamp;
      this.timestampType = timestampType;
   }

   public long getTimestamp() {
      return this.timestamp;
   }

   public String getTimestampType() {
      return this.timestampType;
   }
}
