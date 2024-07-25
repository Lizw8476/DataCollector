package com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.sender;

import com.lmax.disruptor.EventFactory;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.messaging.OracleCDCOriginEnvelope;

public class SenderEnvelope extends OracleCDCOriginEnvelope implements EventFactory {
   public void setup() {
   }

   public void clear() {
      super.clear();
   }

   public SenderEnvelope newInstance() {
      return new SenderEnvelope();
   }
}
