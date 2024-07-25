package com.streamsets.datacollector.lineage;

import com.streamsets.datacollector.stagelibrary.StageLibraryTask;
import com.streamsets.datacollector.util.Configuration;
import dagger.Module;
import dagger.Provides;
import javax.inject.Singleton;

@Module(
   injects = {LineagePublisherTask.class},
   library = true,
   complete = false
)
public class LineageModule {
   @Provides
   @Singleton
   public LineagePublisherTask provideLineagePublisher(Configuration configuration, StageLibraryTask stageLibraryTask) {
      return new LineagePublisherTaskImpl(configuration, stageLibraryTask);
   }
}
