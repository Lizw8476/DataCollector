package com.streamsets.datacollector.execution;

import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.dc.execution.manager.standalone.ThreadUsage;
import java.util.EventListener;
import java.util.Map;

public interface StateEventListener extends EventListener {
   void onStateChange(PipelineState var1, PipelineState var2, String var3, ThreadUsage var4, Map var5) throws PipelineException;
}
