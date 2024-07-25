package com.streamsets.pipeline.stage.util.scripting;

import java.util.concurrent.locks.ReentrantLock;

public class TimedReentrantLock extends ReentrantLock {
   private long startLockTime;

   public long timeLock() {
      long waitStartTime = System.currentTimeMillis();
      super.lock();
      this.startLockTime = System.currentTimeMillis();
      return this.startLockTime - waitStartTime;
   }

   public long timeUnlock() {
      super.unlock();
      return System.currentTimeMillis() - this.startLockTime;
   }
}
