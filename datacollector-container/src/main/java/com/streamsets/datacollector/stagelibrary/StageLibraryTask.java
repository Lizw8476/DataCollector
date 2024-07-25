package com.streamsets.datacollector.stagelibrary;

import com.streamsets.datacollector.config.ConnectionDefinition;
import com.streamsets.datacollector.config.LineagePublisherDefinition;
import com.streamsets.datacollector.config.PipelineDefinition;
import com.streamsets.datacollector.config.PipelineFragmentDefinition;
import com.streamsets.datacollector.config.PipelineRulesDefinition;
import com.streamsets.datacollector.config.ServiceDefinition;
import com.streamsets.datacollector.config.StageDefinition;
import com.streamsets.datacollector.config.StageLibraryDefinition;
import com.streamsets.datacollector.config.StageLibraryDelegateDefinitition;
import com.streamsets.datacollector.restapi.bean.StageLibraryInfoJson;
import com.streamsets.datacollector.task.Task;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface StageLibraryTask extends Task, ClassLoaderReleaser {
   String STAGES_DEFINITION_RESOURCE = "PipelineStages.json";
   String EL_DEFINITION_RESOURCE = "ElDefinitions.json";
   String LINEAGE_PUBLISHERS_DEFINITION_RESOURCE = "LineagePublishers.json";
   String CREDENTIAL_STORE_DEFINITION_RESOURCE = "CredentialStores.json";
   String SERVICE_DEFINITION_RESOURCE = "Services.json";
   String INTERCEPTOR_DEFINITION_RESOURCE = "Interceptors.json";
   String DELEGATE_DEFINITION_RESOURCE = "Delegates.json";
   String CONNECTIONS_DEFINITION_RESOURCE = "Connections.json";
   String CONNECTION_VERIFIERS_DEFINITION_RESOURCE = "ConnectionVerifiers.json";

   PipelineDefinition getPipeline();

   PipelineFragmentDefinition getPipelineFragment();

   PipelineRulesDefinition getPipelineRules();

   List getStages();

   List getLineagePublisherDefinitions();

   LineagePublisherDefinition getLineagePublisherDefinition(String var1, String var2);

   List getCredentialStoreDefinitions();

   List getServiceDefinitions();

   ServiceDefinition getServiceDefinition(Class var1, boolean var2);

   List getInterceptorDefinitions();

   StageDefinition getStage(String var1, String var2, boolean var3);

   Map getLibraryNameAliases();

   Map getStageNameAliases();

   List getStageLibraryDelegateDefinitions();

   StageLibraryDelegateDefinitition getStageLibraryDelegateDefinition(String var1, Class var2);

   List<StageLibraryDefinition> getLoadedStageLibraries();

   List getRepositoryManifestList();

   boolean isMultipleOriginSupported();

   List getLegacyStageLibs();

   Map getEventDefinitions();

   StageLibraryDefinition getStageLibraryDefinition(String var1);

   Collection<ConnectionDefinition> getConnections();

   ConnectionDefinition getConnection(String var1);

   Set getConnectionVerifiers(String var1);

   List getStageDefinitionMinimalList();
}
