package com.streamsets.datacollector.execution;

import com.streamsets.datacollector.store.PipelineStoreException;
import com.streamsets.pipeline.api.ExecutionMode;

import java.util.List;
import java.util.Map;

public interface FragmentStateStore {
   PipelineState edited(String var1, String var2, String var3, ExecutionMode var4, boolean var5, Map var6) throws PipelineStoreException;

   void delete(String var1, String var2) throws PipelineStoreException;

   PipelineState saveState(String var1, String var2, String var3, PipelineStatus var4, String var5, Map var6, ExecutionMode var7, String var8, int var9, long var10) throws PipelineStoreException;

   PipelineState getState(String var1, String var2) throws PipelineStoreException;

   PipelineState getStateFromRunHistory(String var1, String var2) throws PipelineStoreException;

   List getHistory(String var1, String var2, boolean var3) throws PipelineStoreException;

   void deleteHistory(String var1, String var2);

   void init();

   void destroy();
}
