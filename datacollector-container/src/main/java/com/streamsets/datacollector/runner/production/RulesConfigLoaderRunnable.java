package com.streamsets.datacollector.runner.production;

import com.streamsets.datacollector.execution.runner.common.RulesConfigLoader;
import com.streamsets.datacollector.execution.runner.common.ThreadHealthReporter;
import com.streamsets.datacollector.runner.Observer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RulesConfigLoaderRunnable implements Runnable {
   public static final int SCHEDULED_DELAY = 2;
   public static final String RUNNABLE_NAME = "RulesConfigLoaderRunnable";
   private static final Logger LOG = LoggerFactory.getLogger(RulesConfigLoaderRunnable.class);
   private final RulesConfigLoader rulesConfigLoader;
   private final Observer observer;
   private final ThreadHealthReporter threadHealthReporter;

   public RulesConfigLoaderRunnable(ThreadHealthReporter threadHealthReporter, RulesConfigLoader rulesConfigLoader, Observer observer) {
      this.rulesConfigLoader = rulesConfigLoader;
      this.observer = observer;
      this.threadHealthReporter = threadHealthReporter;
   }

   public void run() {
      String originalName = Thread.currentThread().getName();
      Thread.currentThread().setName(originalName + "-" + "RulesConfigLoaderRunnable");

      try {
         this.threadHealthReporter.reportHealth("RulesConfigLoaderRunnable", 2, System.currentTimeMillis());
         this.rulesConfigLoader.load(this.observer);
         return;
      } catch (Exception var6) {
         LOG.warn("Stopping the Rules Config Loader, Reason: {}", var6.toString(), var6);
      } finally {
         Thread.currentThread().setName(originalName);
      }

   }
}
