package com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.writer;

import com.lmax.disruptor.RingBuffer;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.messaging.OracleCDCOriginDisruptor;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.OracleCDCEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.sender.SenderEnvelope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.sender.SenderMessage;

public class WriterEventHandler extends OracleCDCEventHandler {
   public WriterEventHandler(OracleCDCOriginRealm realm) {
      super(realm);
   }

   public void onEvent(WriterEnvelope envelope, long sequence, boolean endOfBatch) {
      this.getRealm().getDataHandler().write(envelope, sequence, endOfBatch, this);
   }

   public void translateTo(SenderEnvelope envelope, long sequence, SenderMessage message) {
      this.getRealm().getDataHandler().buildSenderMessage(envelope, sequence, message);
   }

   public void onTimeout(long sequence) throws Exception {
      LogVault.error((String)"Unexpected timeout handling sequence from Writer {}", (Object)sequence);
   }

   public OracleCDCOriginDisruptor getSourceDisruptor() {
      return this.getRealm().getBucketVault().getWriterBucket().getDisruptor();
   }

   public OracleCDCOriginDisruptor getTargetDisruptor() {
      return this.getRealm().getBucketVault().getSenderBucket().getDisruptor();
   }

   public RingBuffer getSourceQueue() {
      return this.getSourceDisruptor().getRingBuffer();
   }

   public RingBuffer getTargetQueue() {
      return this.getTargetDisruptor().getRingBuffer();
   }
}
