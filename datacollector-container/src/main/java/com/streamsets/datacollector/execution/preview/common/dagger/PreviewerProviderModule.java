package com.streamsets.datacollector.execution.preview.common.dagger;

import com.streamsets.datacollector.execution.executor.ExecutorModule;
import com.streamsets.datacollector.execution.manager.PreviewerProvider;
import com.streamsets.datacollector.execution.preview.common.PreviewerProviderImpl;
import dagger.Module;
import dagger.Provides;
import javax.inject.Singleton;

@Module(
   injects = {PreviewerProvider.class},
        complete = false,
   includes = {ExecutorModule.class}
)
public class PreviewerProviderModule {
   @Provides
   @Singleton
   public PreviewerProvider providePreviewerProvider(PreviewerProviderImpl previewerProvider) {
      return previewerProvider;
   }
}
