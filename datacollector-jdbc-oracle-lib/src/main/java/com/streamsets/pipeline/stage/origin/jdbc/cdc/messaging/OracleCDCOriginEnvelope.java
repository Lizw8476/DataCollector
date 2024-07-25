package com.streamsets.pipeline.stage.origin.jdbc.cdc.messaging;

import java.util.concurrent.atomic.AtomicLong;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public abstract class OracleCDCOriginEnvelope {
   private final AtomicLong keyGenerator = new AtomicLong(-1L);
   private final long key = this.newKey();
   private OracleCDCOriginMessage message;

   protected OracleCDCOriginEnvelope() {
   }

   private long newKey() {
      return this.keyGenerator.incrementAndGet();
   }

   public abstract void setup();

   public void clear() {
      this.setMessage(null);
   }

   public long getKey() {
      return this.key;
   }

   public OracleCDCOriginMessage getMessage() {
      return this.message;
   }

   public OracleCDCOriginEnvelope setMessage(OracleCDCOriginMessage message) {
      this.message = message;
      return this;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("key", this.key).append("message", this.message).toString();
   }
}
