package com.streamsets.datacollector.store;

import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.PipelineFragmentConfiguration;
import com.streamsets.datacollector.config.RuleDefinitions;
import com.streamsets.datacollector.execution.StateEventListener;
import com.streamsets.datacollector.restapi.bean.PipelineEnvelopeJson;
import com.streamsets.datacollector.task.Task;
import com.streamsets.datacollector.util.PipelineException;
import java.util.List;
import java.util.Map;

public interface PipelineStoreTask extends Task {
   int SCHEMA_VERSION = 6;
   int RULE_DEFINITIONS_SCHEMA_VERSION = 3;
   int FRAGMENT_SCHEMA_VERSION = 2;

   PipelineConfiguration create(String var1, String var2, String var3, String var4, boolean var5, boolean var6, Map var7) throws PipelineException;

   void delete(String var1) throws PipelineException;

   List<PipelineInfo> getPipelines() throws PipelineStoreException;

   PipelineInfo getInfo(String var1) throws PipelineException;

   List getHistory(String var1) throws PipelineException;

   PipelineConfiguration save(String var1, String var2, String var3, String var4, PipelineConfiguration var5, boolean var6) throws PipelineException;

   PipelineConfiguration load(String var1, String var2) throws PipelineException;

   boolean hasPipeline(String var1) throws PipelineException;

   RuleDefinitions retrieveRules(String var1, String var2) throws PipelineException;

   RuleDefinitions storeRules(String var1, String var2, RuleDefinitions var3, boolean var4) throws PipelineException;

   boolean deleteRules(String var1) throws PipelineException;

   boolean isRemotePipeline(String var1, String var2) throws PipelineStoreException;

   void saveUiInfo(String var1, String var2, Map var3) throws PipelineException;

   PipelineConfiguration saveMetadata(String var1, String var2, String var3, Map var4) throws PipelineException;

   void registerStateListener(StateEventListener var1);

   PipelineFragmentConfiguration createPipelineFragment(String var1, String var2, String var3, String var4, boolean var5) throws PipelineException;

   List getSamplePipelines() throws PipelineStoreException;

   PipelineEnvelopeJson loadSamplePipeline(String var1) throws PipelineException;
}
