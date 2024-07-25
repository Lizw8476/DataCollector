package com.streamsets.pipeline.stage.origin.jdbc.cdc.threading;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.util.Iterator;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.ThreadFactory;
import org.jetbrains.annotations.NotNull;

public class OracleCDCOriginBasicExecutor implements Executor {
   private final ThreadFactory factory;
   private final Queue threads = new ConcurrentLinkedQueue();

   public OracleCDCOriginBasicExecutor(ThreadFactory factory) {
      this.factory = factory;
   }

   public void execute(@NotNull Runnable command) {
      Thread thread = this.factory.newThread(command);
      if (null == thread) {
         throw new RuntimeException("Failed to create thread to run: " + command);
      } else {
         thread.start();
         this.threads.add(thread);
      }
   }

   public Queue getThreads() {
      return this.threads;
   }

   public String toString() {
      return "BasicExecutor{threads=" + this.dumpThreadInfo() + '}';
   }

   private String dumpThreadInfo() {
      StringBuilder stringBuilder = new StringBuilder();
      ThreadMXBean threadMXBean = ManagementFactory.getThreadMXBean();
      Iterator var3 = this.threads.iterator();

      while(var3.hasNext()) {
         Thread thread = (Thread)var3.next();
         ThreadInfo threadInfo = threadMXBean.getThreadInfo(thread.getId());
         stringBuilder.append("{");
         stringBuilder.append("name=").append(thread.getName()).append(",");
         stringBuilder.append("id=").append(thread.getId()).append(",");
         stringBuilder.append("state=").append(threadInfo.getThreadState()).append(",");
         stringBuilder.append("lockInfo=").append(threadInfo.getLockInfo());
         stringBuilder.append("}");
      }

      return stringBuilder.toString();
   }
}
