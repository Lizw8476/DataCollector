package com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.delver;

import com.lmax.disruptor.RingBuffer;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.messaging.OracleCDCOriginDisruptor;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.messaging.OracleCDCOriginEnvelope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.logging.LogVault;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.OracleCDCEventHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.reader.ReaderEnvelope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.reader.ReaderMessage;
import java.util.concurrent.Future;

public class DelverEventHandler extends OracleCDCEventHandler {
   public DelverEventHandler(OracleCDCOriginRealm realm) {
      super(realm);
   }

   public void onEvent(OracleCDCOriginEnvelope event, long sequence, boolean endOfBatch) throws Exception {
      throw new UnsupportedOperationException();
   }

   public void translateTo(ReaderEnvelope envelope, long sequence, ReaderMessage message) {
      this.getRealm().getDataHandler().buildReaderMessage(envelope, sequence, message);
   }

   public void onTimeout(long sequence) throws Exception {
      LogVault.error((String)"Unexpected timeout handling sequence from Delver {}", (Object)sequence);
   }

   public Future delve() {
      return this.getRealm().getDataHandler().delve(this);
   }

   public OracleCDCOriginDisruptor getSourceDisruptor() {
      return null;
   }

   public OracleCDCOriginDisruptor getTargetDisruptor() {
      return this.getRealm().getBucketVault().getReaderBucket().getDisruptor();
   }

   public RingBuffer getSourceQueue() {
      return null;
   }

   public RingBuffer getTargetQueue() {
      return this.getTargetDisruptor().getRingBuffer();
   }
}
