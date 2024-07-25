package com.streamsets.pipeline.stage.origin.jdbc.cdc.worker.reader;

import com.lmax.disruptor.EventHandler;

public class ReaderClearingEventHandler implements EventHandler {
   public void onEvent(ReaderEnvelope envelope, long sequence, boolean endOfBatch) throws Exception {
      envelope.clear();
   }
}
