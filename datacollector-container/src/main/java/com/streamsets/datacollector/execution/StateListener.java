package com.streamsets.datacollector.execution;

import com.streamsets.datacollector.runner.PipelineRuntimeException;
import java.util.Map;

public interface StateListener {
   void stateChanged(PipelineStatus var1, String var2, Map var3) throws PipelineRuntimeException;
}
