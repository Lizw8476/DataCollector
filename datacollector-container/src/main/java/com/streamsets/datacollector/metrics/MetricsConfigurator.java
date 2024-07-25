package com.streamsets.datacollector.metrics;

import com.codahale.metrics.Counter;
import com.codahale.metrics.ExponentiallyDecayingReservoir;
import com.codahale.metrics.Gauge;
import com.codahale.metrics.Histogram;
import com.codahale.metrics.Meter;
import com.codahale.metrics.Metric;
import com.codahale.metrics.MetricRegistry;
import com.codahale.metrics.SlidingTimeWindowReservoir;
import com.codahale.metrics.Timer;
import java.security.AccessController;
import java.security.PrivilegedAction;
import java.util.*;
import java.util.concurrent.TimeUnit;

public class MetricsConfigurator {
   public static final String JMX_PIPELINE_PREFIX = "sdc.pipeline.";
   public static final String JMX_FRAMEWORK_PREFIX = "sdc.pipeline.";
   public static final String METER_SUFFIX = ".meter";
   public static final String COUNTER_SUFFIX = ".counter";
   public static final String HISTOGRAM_M5_SUFFIX = ".histogramM5";
   public static final String TIMER_SUFFIX = ".timer";
   public static final String GAUGE_SUFFIX = ".gauge";
   private static MetricRegistry sdcMetrics;
   private static List<String> runningPipelines = new ArrayList();

   private MetricsConfigurator() {
   }

   private static String metricName(String name, String type) {
      return name.endsWith(type) ? name : name + type;
   }

   private static String jmxPipelinePrefix(String pipelineName, String pipelineRev) {
      return "sdc.pipeline." + pipelineName + "." + pipelineRev + ".";
   }

   private static <T extends Metric> T create(
           MetricRegistry metrics,
           final T metric,
           final String name,
           final String pipelineName,
           final String pipelineRev
   ) {
      final String jmxNamePrefix = jmxPipelinePrefix(pipelineName, pipelineRev);
      final MetricRegistry metricRegistry = sdcMetrics;
      if (metricRegistry != null && runningPipelines.contains(jmxNamePrefix)) {
         AccessController.doPrivileged(new PrivilegedAction<Void>() {
            @Override
            public Void run() {
               String metricName = jmxNamePrefix + name;
               if(!metricRegistry.getNames().contains(metricName)) {
                  metricRegistry.register(metricName, metric);
               }
               return null;
            }
         });
      }
      return metrics.register(name, metric);
   }

   public static Timer createStageTimer(MetricRegistry metrics, String nameSuffix, String pipelineName, String pipelineRev) {
      String name = metricName(nameSuffix, ".timer");
      return metrics.getTimers().containsKey(name) ? (Timer)metrics.getTimers().get(name) : createTimer(metrics, nameSuffix, pipelineName, pipelineRev);
   }

   public static Timer createTimer(MetricRegistry metrics, String name, String pipelineName, String pipelineRev) {
      return create(metrics, new Timer(new SlidingTimeWindowReservoir(60L, TimeUnit.SECONDS)), metricName(name, ".timer"), pipelineName, pipelineRev);
   }

   public static Meter createStageMeter(MetricRegistry metrics, String nameSuffix, String pipelineName, String pipelineRev) {
      String name = metricName(nameSuffix, ".meter");
      return metrics.getMeters().containsKey(name) ? (Meter)metrics.getMeters().get(name) : createMeter(metrics, nameSuffix, pipelineName, pipelineRev);
   }

   public static Meter createMeter(MetricRegistry metrics, String name, String pipelineName, String pipelineRev) {
      return create(metrics, new ExtendedMeter(), metricName(name, ".meter"), pipelineName, pipelineRev);
   }

   public static Counter createStageCounter(MetricRegistry metrics, String nameSuffix, String pipelineName, String pipelineRev) {
      String name = metricName(nameSuffix, ".counter");
      return metrics.getCounters().containsKey(name) ? (Counter)metrics.getCounters().get(name) : createCounter(metrics, nameSuffix, pipelineName, pipelineRev);
   }

   public static Counter createCounter(MetricRegistry metrics, String name, String pipelineName, String pipelineRev) {
      return create(metrics, new Counter(), metricName(name, ".counter"), pipelineName, pipelineRev);
   }

   public static Histogram createStageHistogram5Min(MetricRegistry metrics, String nameSuffix, String pipelineName, String pipelineRev) {
      String name = metricName(nameSuffix, ".histogramM5");
      return metrics.getHistograms().containsKey(name) ? (Histogram)metrics.getHistograms().get(name) : createHistogram5Min(metrics, nameSuffix, pipelineName, pipelineRev);
   }

   public static Histogram createHistogram5Min(MetricRegistry metrics, String name, String pipelineName, String pipelineRev) {
      return create(metrics, new Histogram(new ExponentiallyDecayingReservoir()), metricName(name, ".histogramM5"), pipelineName, pipelineRev);
   }

   public static Gauge<Map<String, Object>> createFrameworkGauge(MetricRegistry metricRegistry, String componentName, String metricName, Comparator comparator) {
      String fullName = "sdc.pipeline." + componentName + "." + metricName + ".gauge";
      Gauge<Map<String, Object>> gauge = new MapGauge(comparator);
      return metricRegistry.register(fullName, gauge);
   }

   public static Gauge<Map<String, Object>> createStageGauge(MetricRegistry metrics, String nameSuffix, Comparator<String> comparator, final String pipelineName, final String pipelineRev) {
      String name = metricName(nameSuffix, ".gauge");
      return metrics.getGauges().containsKey(name) ? metrics.getGauges().get(name) : createGauge(metrics, nameSuffix, comparator, pipelineName, pipelineRev);
   }

   public static Gauge<Map<String, Object>> createGauge(MetricRegistry metrics, String name, Comparator<String> comparator, final String pipelineName, final String pipelineRev) {
      return create(metrics, new MapGauge(comparator), metricName(name, ".gauge"), pipelineName, pipelineRev);
   }

   public static Gauge<Map<String, Object>> createGauge(MetricRegistry metrics, String name, Gauge gauge, final String pipelineName, final String pipelineRev) {
      return create(metrics, gauge, metricName(name, ".gauge"), pipelineName, pipelineRev);
   }

   public static Counter getCounter(MetricRegistry metrics, String name) {
      return (Counter)metrics.getCounters().get(metricName(name, ".counter"));
   }

   public static ExtendedMeter getMeter(MetricRegistry metrics, String name) {
      return (ExtendedMeter)metrics.getMeters().get(metricName(name, ".meter"));
   }

   public static Histogram getHistogram(MetricRegistry metrics, String name) {
      return (Histogram)metrics.getHistograms().get(metricName(name, ".histogramM5"));
   }

   public static Timer getTimer(MetricRegistry metrics, String name) {
      return (Timer)metrics.getTimers().get(metricName(name, ".timer"));
   }

   public static Gauge getGauge(MetricRegistry metrics, String name) {
      return (Gauge)metrics.getGauges().get(metricName(name, ".gauge"));
   }

   private static boolean remove(MetricRegistry metrics, final String name, String pipelineName, String pipelineRev) {
      final String jmxNamePrefix = jmxPipelinePrefix(pipelineName, pipelineRev);
      final MetricRegistry metricRegistry = sdcMetrics;
      if (metricRegistry != null) {
         AccessController.doPrivileged(new PrivilegedAction() {
            public Void run() {
               metricRegistry.remove(jmxNamePrefix + name);
               return null;
            }
         });
      }

      return metrics.remove(name);
   }

   public static boolean removeGauge(MetricRegistry metrics, String name, String pipelineName, String pipelineRev) {
      return remove(metrics, metricName(name, ".gauge"), pipelineName, pipelineRev);
   }

   public static boolean removeMeter(MetricRegistry metrics, String name, String pipelineName, String pipelineRev) {
      return remove(metrics, metricName(name, ".meter"), pipelineName, pipelineRev);
   }

   public static boolean removeCounter(MetricRegistry metrics, String name, String pipelineName, String pipelineRev) {
      return remove(metrics, metricName(name, ".counter"), pipelineName, pipelineRev);
   }

   public static boolean removeStageGauge(MetricRegistry metrics, String name, String pipelineName, String pipelineRev) {
      return remove(metrics, metricName(name, ".gauge"), pipelineName, pipelineRev);
   }

   public static boolean removeStageMeter(MetricRegistry metrics, String name, String pipelineName, String pipelineRev) {
      return remove(metrics, metricName(name, ".meter"), pipelineName, pipelineRev);
   }

   public static boolean removeStageCounter(MetricRegistry metrics, String name, String pipelineName, String pipelineRev) {
      return remove(metrics, metricName(name, ".counter"), pipelineName, pipelineRev);
   }

   public static synchronized void registerJmxMetrics(MetricRegistry metrics) {
      sdcMetrics = metrics;
   }

   public static synchronized void registerPipeline(String pipelineName, String pipelineRev) {
      runningPipelines.add(jmxPipelinePrefix(pipelineName, pipelineRev));
   }

   public static synchronized void cleanUpJmxMetrics(String pipelineName, String pipelineRev) {
      final MetricRegistry metricRegistry = sdcMetrics;
      final String jmxNamePrefix = jmxPipelinePrefix(pipelineName, pipelineRev);
      runningPipelines.remove(jmxNamePrefix);
      if (metricRegistry != null) {
         AccessController.doPrivileged(new PrivilegedAction() {
            public Void run() {
               Iterator var1 = metricRegistry.getNames().iterator();

               while(var1.hasNext()) {
                  String name = (String)var1.next();
                  if (name.startsWith(jmxNamePrefix)) {
                     metricRegistry.remove(name);
                  }
               }

               return null;
            }
         });
      }

   }

   public static boolean resetCounter(MetricRegistry metrics, String name) {
      Counter counter = getCounter(metrics, name);
      boolean result = false;
      if (counter != null) {
         counter.dec(counter.getCount());
         result = true;
      }

      return result;
   }
}
