package com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.reader;

import com.lmax.disruptor.EventFactory;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.messaging.OracleCDCOriginEnvelope;

public class ReaderEnvelope extends OracleCDCOriginEnvelope implements EventFactory {
   public void setup() {
   }

   public void clear() {
      super.clear();
   }

   public ReaderEnvelope newInstance() {
      return new ReaderEnvelope();
   }
}
