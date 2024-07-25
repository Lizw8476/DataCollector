package com.streamsets.datacollector.main;

import dagger.Module;

@Module(
   injects = {SlavePipelineTask.class, LogConfigurator.class, RuntimeInfo.class},
   library = true,
   complete = false
)
public class SlavePipelineTaskModule {
}
