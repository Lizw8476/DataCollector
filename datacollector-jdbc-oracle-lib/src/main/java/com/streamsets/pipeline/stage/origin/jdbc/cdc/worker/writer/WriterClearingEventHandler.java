package com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.writer;

import com.lmax.disruptor.EventHandler;

public class WriterClearingEventHandler implements EventHandler {
   public void onEvent(WriterEnvelope envelope, long sequence, boolean endOfBatch) {
      envelope.clear();
   }
}
