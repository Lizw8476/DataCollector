package com.streamsets.datacollector.execution.runner.cluster.dagger;

import com.codahale.metrics.MetricRegistry;
import com.streamsets.datacollector.execution.EventListenerManager;
import com.streamsets.datacollector.execution.PipelineStateStore;
import com.streamsets.datacollector.execution.metrics.MetricsEventRunnable;
import com.streamsets.datacollector.execution.runner.cluster.SlaveCallbackManager;
import com.streamsets.datacollector.execution.runner.common.ThreadHealthReporter;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.util.Configuration;
import dagger.Module;
import dagger.Provides;
import javax.inject.Singleton;

@Module(
   injects = {MetricsEventRunnable.class},
   library = true,
   complete = false
)
public class ClusterMetricEventRunnableModule {
   private final String name;
   private final String rev;

   public ClusterMetricEventRunnableModule(String name, String rev) {
      this.name = name;
      this.rev = rev;
   }

   @Provides
   @Singleton
   public MetricsEventRunnable provideMetricsEventRunnable(Configuration configuration, PipelineStateStore pipelineStateStore, EventListenerManager eventListenerManager, SlaveCallbackManager slaveCallbackManager, RuntimeInfo runtimeInfo) {
      return new MetricsEventRunnable(this.name, this.rev, configuration, pipelineStateStore, null, eventListenerManager, null, slaveCallbackManager, runtimeInfo);
   }
}
