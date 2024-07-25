package com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.merger;

import com.lmax.disruptor.EventHandler;

public class MergerClearingEventHandler implements EventHandler {
   public void onEvent(MergerEnvelope envelope, long sequence, boolean endOfBatch) {
      envelope.clear();
   }
}
