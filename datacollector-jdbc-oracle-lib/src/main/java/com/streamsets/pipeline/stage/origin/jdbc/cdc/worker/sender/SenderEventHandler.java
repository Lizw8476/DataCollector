package com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.sender;

import com.lmax.disruptor.RingBuffer;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.messaging.OracleCDCOriginDisruptor;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.messaging.OracleCDCOriginEnvelope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.messaging.OracleCDCOriginMessage;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.OracleCDCEventHandler;

public class SenderEventHandler extends OracleCDCEventHandler {
   public SenderEventHandler(OracleCDCOriginRealm realm) {
      super(realm);
   }

   public void onEvent(SenderEnvelope envelope, long sequence, boolean endOfBatch) throws Exception {
      this.getRealm().getDataHandler().send(envelope, sequence, endOfBatch, this);
   }

   public void translateTo(OracleCDCOriginEnvelope event, long sequence, OracleCDCOriginMessage arg0) {
      throw new UnsupportedOperationException();
   }

   public void onTimeout(long sequence) throws Exception {
      LogVault.error((String)"Unexpected timeout handling sequence from Sender {}", (Object)sequence);
   }

   public OracleCDCOriginDisruptor getSourceDisruptor() {
      return this.getRealm().getBucketVault().getSenderBucket().getDisruptor();
   }

   public OracleCDCOriginDisruptor getTargetDisruptor() {
      return null;
   }

   public RingBuffer getSourceQueue() {
      return this.getSourceDisruptor().getRingBuffer();
   }

   public RingBuffer getTargetQueue() {
      return null;
   }
}
