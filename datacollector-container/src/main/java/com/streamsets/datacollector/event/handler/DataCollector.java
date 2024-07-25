package com.streamsets.datacollector.event.handler;

import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.RuleDefinitions;
import com.streamsets.datacollector.event.dto.PipelineStartEvent;
import com.streamsets.datacollector.execution.Runner;
import com.streamsets.datacollector.runner.production.SourceOffset;
import com.streamsets.datacollector.util.PipelineException;
import com.streamsets.lib.security.acl.dto.Acl;
import com.streamsets.pipeline.api.StageException;
import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Future;
import java.util.function.Function;

public interface DataCollector {
   void init();

   void start(Runner.StartPipelineContext var1, PipelineStartEvent var2) throws PipelineException, StageException;

   void stop(String var1, String var2, String var3) throws PipelineException;

   void delete(String var1, String var2) throws PipelineException;

   void deleteHistory(String var1, String var2, String var3) throws PipelineException;

   String savePipeline(String var1, String var2, String var3, String var4, SourceOffset var5, PipelineConfiguration var6, RuleDefinitions var7, Acl var8, Map var9, Map var10) throws PipelineException;

   void savePipelineRules(String var1, String var2, RuleDefinitions var3) throws PipelineException;

   void resetOffset(String var1, String var2, String var3) throws PipelineException;

   void validateConfigs(String var1, String var2, String var3, List var4) throws PipelineException;

   String previewConnection(String var1, String var2, String var3, long var4, List var6, Function var7, Map var8);

   String previewPipeline(String var1, String var2, String var3, int var4, int var5, boolean var6, boolean var7, String var8, List var9, long var10, boolean var12, List var13, Function var14, Map var15) throws PipelineException;

   Future stopAndDelete(String var1, String var2, String var3, long var4) throws PipelineException, StageException;

   Collection getPipelines() throws PipelineException, IOException;

   int getPipelineCount() throws PipelineException;

   List getRemotePipelinesWithChanges() throws PipelineException;

   List getUpdateRuntimeInfoEvents() throws PipelineException;

   void syncAcl(Acl var1) throws PipelineException;

   void blobStore(String var1, String var2, long var3, String var5) throws StageException;

   void blobDelete(String var1, String var2) throws StageException;

   void blobDelete(String var1, String var2, long var3) throws StageException;

   void storeConfiguration(Map var1) throws IOException;

   Runner getRunner(String var1, String var2) throws PipelineException;

   List getRemotePipelines() throws PipelineException;
}
