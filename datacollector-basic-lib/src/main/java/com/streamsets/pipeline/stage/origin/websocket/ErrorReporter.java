package com.streamsets.pipeline.stage.origin.websocket;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

public class ErrorReporter {
   private final BlockingQueue errorQueue = new ArrayBlockingQueue(100);

   public boolean report(Exception e) {
      return this.errorQueue.offer(e);
   }

   public List drain() {
      List drained = new ArrayList();
      this.errorQueue.drainTo(drained);
      this.errorQueue.clear();
      return drained;
   }
}
