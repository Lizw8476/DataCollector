package com.streamsets.datacollector.execution.runner.standalone.dagger;

import com.streamsets.datacollector.execution.runner.standalone.StandaloneRunner;
import dagger.Module;

@Module(
   injects = {StandaloneRunner.class},
   library = true,
   complete = false
)
public class StandaloneRunnerInjectorModule {
}
