package com.streamsets.datacollector.antennadoctor;

import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.util.Configuration;
import dagger.Module;
import dagger.Provides;
import javax.inject.Singleton;

@Module(
   injects = {AntennaDoctor.class},
   library = true,
   complete = false
)
public class AntennaDoctorModule {
   @Provides
   @Singleton
   public AntennaDoctor provideAntennaDoctor(RuntimeInfo runtimeInfo, BuildInfo buildInfo, Configuration configuration, StageLibraryTask stageLibraryTask) {
      return new AntennaDoctor("datacollector", runtimeInfo, buildInfo, configuration, stageLibraryTask);
   }
}
