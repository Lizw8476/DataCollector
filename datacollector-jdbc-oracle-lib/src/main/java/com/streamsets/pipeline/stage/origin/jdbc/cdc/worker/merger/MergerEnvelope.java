package com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.merger;

import com.lmax.disruptor.EventFactory;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.messaging.OracleCDCOriginEnvelope;

public class MergerEnvelope extends OracleCDCOriginEnvelope implements EventFactory {
   public MergerEnvelope() {
   }

   public MergerEnvelope(MergerEnvelope envelope) {
   }

   public void setup() {
   }

   public void clear() {
      super.clear();
   }

   public MergerEnvelope newInstance() {
      return new MergerEnvelope();
   }
}
