package com.streamsets.datacollector.execution.runner.common;

import com.codahale.metrics.MetricRegistry;
import com.streamsets.datacollector.creation.PipelineBeanCreator;
import com.streamsets.datacollector.event.json.MetricRegistryJson;
import com.streamsets.datacollector.execution.alerts.AlertManager;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.runner.production.DataRulesEvaluationRequest;
import com.streamsets.datacollector.runner.production.PipelineErrorNotificationRequest;
import com.streamsets.datacollector.runner.production.RulesConfigurationChangeRequest;
import com.streamsets.datacollector.util.Configuration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DataObserverRunnable implements Runnable {
   private static final Logger LOG = LoggerFactory.getLogger(DataObserverRunnable.class);
   public static final String RUNNABLE_NAME = "DataObserverRunnable";
   private static final int SCHEDULED_DELAY = -1;
   private BlockingQueue requestQueue;
   private final DataObserverRunner dataObserverRunner;
   private final ThreadHealthReporter threadHealthReporter;

   public DataObserverRunnable(String name, String rev, ThreadHealthReporter threadHealthReporter, MetricRegistry metrics, AlertManager alertManager, Configuration configuration, RuntimeInfo runtimeInfo, Map resolvedParameters) {
      this.dataObserverRunner = new DataObserverRunner(name, rev, metrics, alertManager, configuration, resolvedParameters);
      this.threadHealthReporter = threadHealthReporter;
      PipelineBeanCreator.prepareForConnections(configuration, runtimeInfo);
   }

   public void setRequestQueue(BlockingQueue requestQueue) {
      this.requestQueue = requestQueue;
   }

   public void setStatsQueue(BlockingQueue statsQueue) {
      this.dataObserverRunner.setStatsQueue(statsQueue);
   }

   public void run() {
      String originalName = Thread.currentThread().getName();
      Thread.currentThread().setName(originalName + "-" + "DataObserverRunnable");

      while(true) {
         try {
            this.threadHealthReporter.reportHealth("DataObserverRunnable", -1, System.currentTimeMillis());

            try {
               Object request = this.requestQueue.poll(1000L, TimeUnit.MILLISECONDS);
               if (request != null) {
                  if (request instanceof DataRulesEvaluationRequest) {
                     this.dataObserverRunner.handleDataRulesEvaluationRequest((DataRulesEvaluationRequest)request);
                  } else if (request instanceof RulesConfigurationChangeRequest) {
                     this.dataObserverRunner.handleConfigurationChangeRequest((RulesConfigurationChangeRequest)request);
                  } else if (request instanceof PipelineErrorNotificationRequest) {
                     this.dataObserverRunner.handlePipelineErrorNotificationRequest((PipelineErrorNotificationRequest)request);
                  } else {
                     LOG.error("Unknown request: " + request.getClass().getName());
                  }
               }
               continue;
            } catch (InterruptedException var6) {
               LOG.debug("Stopping the Pipeline Observer, Reason: {}", var6.toString(), var6);
            }
         } finally {
            Thread.currentThread().setName(originalName);
         }

         return;
      }
   }

   public void setMetricRegistryJson(MetricRegistryJson metricRegistryJson) {
      this.dataObserverRunner.setMetricRegistryJson(metricRegistryJson);
   }

   public List getSampledRecords(String ruleId, int size) {
      return this.dataObserverRunner.getSampledRecords(ruleId, size);
   }
}
