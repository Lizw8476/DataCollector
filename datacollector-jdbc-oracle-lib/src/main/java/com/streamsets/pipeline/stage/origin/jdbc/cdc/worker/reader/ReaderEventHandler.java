package com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.reader;

import com.lmax.disruptor.RingBuffer;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.messaging.OracleCDCOriginDisruptor;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.OracleCDCEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.merger.MergerEnvelope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.merger.MergerMessage;

public class ReaderEventHandler extends OracleCDCEventHandler {
   public ReaderEventHandler(OracleCDCOriginRealm realm) {
      super(realm);
   }

   public void onEvent(ReaderEnvelope envelope, long sequence, boolean endOfBatch) throws Exception {
      this.getRealm().getDataHandler().read(envelope, sequence, endOfBatch, this);
   }

   public void translateTo(MergerEnvelope envelope, long sequence, MergerMessage message) {
      this.getRealm().getDataHandler().buildMergerMessage(envelope, sequence, message);
   }

   public void onTimeout(long sequence) throws Exception {
      LogVault.error((String)"Unexpected timeout handling sequence from Reader {}", (Object)sequence);
   }

   public OracleCDCOriginDisruptor getSourceDisruptor() {
      return this.getRealm().getBucketVault().getReaderBucket().getDisruptor();
   }

   public OracleCDCOriginDisruptor getTargetDisruptor() {
      return this.getRealm().getBucketVault().getMergerBucket().getDisruptor();
   }

   public RingBuffer getSourceQueue() {
      return this.getSourceDisruptor().getRingBuffer();
   }

   public RingBuffer getTargetQueue() {
      return this.getTargetDisruptor().getRingBuffer();
   }
}
