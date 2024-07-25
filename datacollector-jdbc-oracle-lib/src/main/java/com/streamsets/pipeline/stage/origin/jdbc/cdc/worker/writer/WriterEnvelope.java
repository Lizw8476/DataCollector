package com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.writer;

import com.lmax.disruptor.EventFactory;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.messaging.OracleCDCOriginEnvelope;

public class WriterEnvelope extends OracleCDCOriginEnvelope implements EventFactory {
   public void setup() {
   }

   public void clear() {
      super.clear();
   }

   public WriterEnvelope newInstance() {
      return new WriterEnvelope();
   }
}
