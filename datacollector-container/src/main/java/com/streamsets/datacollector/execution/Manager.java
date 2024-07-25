package com.streamsets.datacollector.execution;

import com.streamsets.datacollector.runner.explorer.Explorer;
import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.datacollector.task.Task;
import com.streamsets.datacollector.util.PipelineException;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public interface Manager extends Task {
   Previewer createPreviewer(String var1, String var2, String var3, List var4, Function var5, boolean var6, boolean var7, Map var8) throws PipelineException;

   Previewer getPreviewer(String var1);

   Runner getRunner(String var1, String var2) throws PipelineException;

   List<PipelineState> getPipelines() throws PipelineException;

   int getPipelineCount() throws PipelineException;

   PipelineState getPipelineState(String var1, String var2) throws PipelineException;

   PipelineState getPipelineStateFromRunHistory(String var1, String var2) throws PipelineException;

   boolean isPipelineActive(String var1, String var2) throws PipelineException;

   boolean isRemotePipeline(String var1, String var2) throws PipelineStoreException;

   void addStateEventListener(StateEventListener var1);

   Explorer getExplorer(String var1, String var2, String var3, String var4) throws PipelineException;

   Explorer getExplorer(String var1) throws PipelineException;
}
