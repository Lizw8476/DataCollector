package com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.sender;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.messaging.OracleCDCOriginMessage;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.OracleCDCOriginOffset;
import java.util.concurrent.atomic.AtomicLong;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

public class SenderMessage extends OracleCDCOriginMessage {
   private BatchContext batchContext;
   private OracleCDCOriginOffset offset;
   private AtomicLong batchSize = new AtomicLong();

   public BatchContext getBatchContext() {
      return this.batchContext;
   }

   public SenderMessage setBatchContext(BatchContext batchContext) {
      this.batchContext = batchContext;
      return this;
   }

   public OracleCDCOriginOffset getOffset() {
      return this.offset;
   }

   public void setOffset(OracleCDCOriginOffset offset) {
      this.offset = offset;
   }

   public AtomicLong getBatchSize() {
      return this.batchSize;
   }

   public SenderMessage setBatchSize(long batchSize) {
      this.batchSize.set(batchSize);
      return this;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("root", super.toString()).append("batchContext", this.batchContext).append("offset", this.offset).append("batchSize", this.batchSize.get()).toString();
   }
}
