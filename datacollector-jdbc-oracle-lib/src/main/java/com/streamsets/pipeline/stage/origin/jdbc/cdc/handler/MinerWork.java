package com.streamsets.pipeline.stage.origin.jdbc.cdc.handler;

import java.util.concurrent.atomic.AtomicBoolean;

public class MinerWork {
   private final AtomicBoolean aborted = new AtomicBoolean(false);

   public AtomicBoolean getAborted() {
      return this.aborted;
   }
}
