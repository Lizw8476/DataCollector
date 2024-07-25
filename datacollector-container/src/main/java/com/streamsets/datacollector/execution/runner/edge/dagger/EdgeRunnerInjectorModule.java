package com.streamsets.datacollector.execution.runner.edge.dagger;

import com.streamsets.datacollector.execution.runner.edge.EdgeRunner;
import dagger.Module;

@Module(
   injects = {EdgeRunner.class},
   library = true,
   complete = false
)
public class EdgeRunnerInjectorModule {
}
