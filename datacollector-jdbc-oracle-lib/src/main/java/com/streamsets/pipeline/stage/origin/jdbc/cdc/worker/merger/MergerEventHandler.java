package com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.merger;

import com.lmax.disruptor.RingBuffer;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.messaging.OracleCDCOriginDisruptor;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.OracleCDCEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.writer.WriterEnvelope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.writer.WriterMessage;

public class MergerEventHandler extends OracleCDCEventHandler {
   public MergerEventHandler(OracleCDCOriginRealm realm) {
      super(realm);
   }

   public void onEvent(MergerEnvelope envelope, long sequence, boolean endOfBatch) throws Exception {
      this.getRealm().getDataHandler().merge(envelope, sequence, endOfBatch, this);
   }

   public void translateTo(WriterEnvelope envelope, long sequence, WriterMessage message) {
      this.getRealm().getDataHandler().buildWriterMessage(envelope, sequence, message);
   }

   public void onTimeout(long sequence) throws Exception {
      LogVault.error((String)"Unexpected timeout handling sequence from Merger {}", (Object)sequence);
   }

   public OracleCDCOriginDisruptor getSourceDisruptor() {
      return this.getRealm().getBucketVault().getMergerBucket().getDisruptor();
   }

   public OracleCDCOriginDisruptor getTargetDisruptor() {
      return this.getRealm().getBucketVault().getWriterBucket().getDisruptor();
   }

   public RingBuffer getSourceQueue() {
      return this.getSourceDisruptor().getRingBuffer();
   }

   public RingBuffer getTargetQueue() {
      return this.getTargetDisruptor().getRingBuffer();
   }
}
