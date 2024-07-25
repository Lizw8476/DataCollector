package com.streamsets.datacollector.execution.manager;

import com.streamsets.datacollector.execution.Runner;
import com.streamsets.pipeline.api.ExecutionMode;
import dagger.ObjectGraph;

public interface RunnerProvider {
   Runner createRunner(String var1, String var2, ObjectGraph var3, ExecutionMode var4);
}
