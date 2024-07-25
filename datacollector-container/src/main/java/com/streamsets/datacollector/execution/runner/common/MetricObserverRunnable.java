package com.streamsets.datacollector.execution.runner.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MetricObserverRunnable implements Runnable {
   public static final int SCHEDULED_DELAY = 1;
   public static final String RUNNABLE_NAME = "MetricObserverRunnable";
   private static final Logger LOG = LoggerFactory.getLogger(MetricObserverRunnable.class);
   private final MetricsObserverRunner metricsObserverRunner;
   private final ThreadHealthReporter threadHealthReporter;

   public MetricObserverRunnable(ThreadHealthReporter threadHealthReporter, MetricsObserverRunner metricsObserverRunner) {
      this.metricsObserverRunner = metricsObserverRunner;
      this.threadHealthReporter = threadHealthReporter;
   }

   public void run() {
      String originalName = Thread.currentThread().getName();
      Thread.currentThread().setName(originalName + "-" + "MetricObserverRunnable");

      try {
         this.threadHealthReporter.reportHealth("MetricObserverRunnable", 1, System.currentTimeMillis());
         this.metricsObserverRunner.evaluate();
      } finally {
         Thread.currentThread().setName(originalName);
      }

   }
}
