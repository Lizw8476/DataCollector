package com.streamsets.datacollector.usagestats;

import com.streamsets.datacollector.activation.Activation;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.SysInfo;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import java.util.Collections;
import java.util.List;

public class DCStatsCollectorTask extends AbstractStatsCollectorTask {
   public DCStatsCollectorTask(BuildInfo buildInfo, RuntimeInfo runtimeInfo, Configuration config, SafeScheduledExecutorService executorService, SysInfo sysInfo, Activation activation) {
      super(buildInfo, runtimeInfo, config, executorService, sysInfo, activation);
   }

   protected List provideStatsExtensions() {
      return Collections.emptyList();
   }

   public boolean reportTelemetryStats(String rawStats) {
      return this.getTelemetryStatsInfo().reportStats(rawStats);
   }
}
