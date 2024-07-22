package com.streamsets.datacollector.store;

import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.config.PipelineFragmentConfiguration;
import com.streamsets.datacollector.config.RuleDefinitions;
import com.streamsets.datacollector.execution.StateEventListener;
import com.streamsets.datacollector.restapi.bean.PipelineEnvelopeJson;
import com.streamsets.datacollector.restapi.bean.PipelineFragmentEnvelopeJson;
import com.streamsets.datacollector.task.Task;
import com.streamsets.datacollector.util.PipelineException;

import java.util.List;
import java.util.Map;

public interface FragmentStoreTask extends Task {
   int SCHEMA_VERSION = 6;
   int RULE_DEFINITIONS_SCHEMA_VERSION = 3;
   int FRAGMENT_SCHEMA_VERSION = 2;

   PipelineFragmentConfiguration create(String var1, String var2, String var3, String var4, boolean var5, boolean var6, Map var7) throws PipelineException;

   void delete(String var1) throws PipelineException;

   List<PipelineInfo> getFragments() throws PipelineStoreException;

   PipelineInfo getInfo(String var1) throws PipelineException;

   List getHistory(String var1) throws PipelineException;

   PipelineFragmentConfiguration save(String var1, String var2, String var3, String var4, PipelineFragmentConfiguration var5, boolean var6) throws PipelineException;

   PipelineFragmentConfiguration load(String var1, String var2) throws PipelineException;

   boolean hasFragment(String var1) throws PipelineException;

   RuleDefinitions retrieveRules(String var1, String var2) throws PipelineException;

   RuleDefinitions storeRules(String var1, String var2, RuleDefinitions var3, boolean var4) throws PipelineException;

   boolean deleteRules(String var1) throws PipelineException;

   boolean isRemoteFragment(String var1, String var2) throws PipelineStoreException;

   void saveUiInfo(String var1, String var2, Map var3) throws PipelineException;

   PipelineFragmentConfiguration saveMetadata(String var1, String var2, String var3, Map var4) throws PipelineException;

   void registerStateListener(StateEventListener var1);

   List getSampleFragments() throws PipelineStoreException;

   PipelineFragmentEnvelopeJson loadSampleFragment(String var1) throws PipelineException;
}
