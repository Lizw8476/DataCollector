package com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.sender;

import com.lmax.disruptor.EventHandler;

public class SenderClearingEventHandler implements EventHandler {
   public void onEvent(SenderEnvelope envelope, long sequence, boolean endOfBatch) throws Exception {
      envelope.clear();
   }
}
