package com.streamsets.datacollector.execution.runner.common;

import com.codahale.metrics.Gauge;
import com.codahale.metrics.MetricRegistry;
import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.metrics.MetricsConfigurator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Named;

public class ThreadHealthReporter {
   private static final String HEALTH_PREFIX = "health.";
   private Map threadToGaugeMap;
   private MetricRegistry metrics;
   private final String name;
   private final String rev;

   @Inject
   public ThreadHealthReporter(@Named("name") String name, @Named("rev") String rev, MetricRegistry metrics) {
      this.name = name;
      this.rev = rev;
      this.threadToGaugeMap = new HashMap();
      this.metrics = metrics;
   }

   public boolean reportHealth(String threadName, int scheduledDelay, long timestamp) {
      ThreadHealthReport threadHealthReport = new ThreadHealthReport(threadName, scheduledDelay, timestamp);
      if (this.threadToGaugeMap.containsKey(threadName)) {
         ((ThreadHealthReportGauge)this.threadToGaugeMap.get(threadName)).setThreadHealthReport(threadHealthReport);
         return true;
      } else {
         return false;
      }
   }

   public boolean register(String threadName) {
      if (this.threadToGaugeMap.containsKey(threadName)) {
         return false;
      } else {
         ThreadHealthReportGauge threadHealthReportGauge = new ThreadHealthReportGauge();
         MetricsConfigurator.createGauge(this.metrics, getHealthGaugeName(threadName), (Gauge)threadHealthReportGauge, this.name, this.rev);
         this.threadToGaugeMap.put(threadName, threadHealthReportGauge);
         return true;
      }
   }

   public boolean unregister(String threadName) {
      if (this.threadToGaugeMap.containsKey(threadName)) {
         this.threadToGaugeMap.remove(threadName);
         return MetricsConfigurator.removeGauge(this.metrics, getHealthGaugeName(threadName), this.name, this.rev);
      } else {
         return true;
      }
   }

   public void setMetrics(MetricRegistry metrics) {
      this.metrics = metrics;
   }

   public void destroy() {
      Iterator var1 = this.threadToGaugeMap.keySet().iterator();

      while(var1.hasNext()) {
         String threadName = (String)var1.next();
         MetricsConfigurator.removeGauge(this.metrics, getHealthGaugeName(threadName), this.name, this.rev);
      }

      this.threadToGaugeMap.clear();
   }

   @VisibleForTesting
   static String getHealthGaugeName(String threadName) {
      return "health." + threadName;
   }

   @VisibleForTesting
   static class ThreadHealthReport {
      private final String threadName;
      private final int scheduledDelay;
      private final long timestamp;

      public ThreadHealthReport(String threadName, int scheduledDelay, long timestamp) {
         this.threadName = threadName;
         this.scheduledDelay = scheduledDelay;
         this.timestamp = timestamp;
      }

      public String getThreadName() {
         return this.threadName;
      }

      public int getScheduledDelay() {
         return this.scheduledDelay;
      }

      public long getTimestamp() {
         return this.timestamp;
      }
   }

   @VisibleForTesting
   static class ThreadHealthReportGauge implements Gauge {
      private volatile ThreadHealthReport threadHealthReport;

      public void setThreadHealthReport(ThreadHealthReport threadHealthReport) {
         this.threadHealthReport = threadHealthReport;
      }

      public ThreadHealthReport getValue() {
         return this.threadHealthReport;
      }
   }
}
