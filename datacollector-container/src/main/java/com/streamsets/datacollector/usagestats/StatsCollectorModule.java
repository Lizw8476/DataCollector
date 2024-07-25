package com.streamsets.datacollector.usagestats;

import com.streamsets.datacollector.activation.Activation;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.SysInfo;
import com.streamsets.datacollector.util.SysInfoModule;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import dagger.Module;
import dagger.Provides;
import javax.inject.Named;
import javax.inject.Singleton;

@Module(
   library = true,
   complete = false,
   injects = {StatsCollector.class},
   includes = {SysInfoModule.class}
)
public class StatsCollectorModule {
   @Provides
   @Singleton
   public StatsCollector provideStatsCollector(BuildInfo buildInfo, RuntimeInfo runtimeInfo, Configuration config, @Named("runnerExecutor") SafeScheduledExecutorService executorService, SysInfo sysInfo, Activation activation) {
      return new DCStatsCollectorTask(buildInfo, runtimeInfo, config, executorService, sysInfo, activation);
   }
}
