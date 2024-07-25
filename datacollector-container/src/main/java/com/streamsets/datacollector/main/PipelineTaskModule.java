package com.streamsets.datacollector.main;

import dagger.Module;

@Module(
   injects = {PipelineTask.class, LogConfigurator.class, RuntimeInfo.class},
   library = true,
   complete = false
)
public class PipelineTaskModule {
}
