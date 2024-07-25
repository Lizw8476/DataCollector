package com.streamsets.datacollector.util;

import com.streamsets.datacollector.main.RuntimeInfo;
import dagger.Module;
import dagger.Provides;
import javax.inject.Singleton;

@Module(
   library = true,
   complete = false,
   injects = {SysInfo.class}
)
public class SysInfoModule {
   @Provides
   @Singleton
   public SysInfo provideSysInfo(RuntimeInfo runtimeInfo) {
      return new SysInfo(runtimeInfo);
   }
}
