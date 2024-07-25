package com.streamsets.datacollector.client.api;

import com.streamsets.datacollector.client.ApiClient;
import com.streamsets.datacollector.client.ApiException;
import com.streamsets.datacollector.client.Configuration;
import com.streamsets.datacollector.client.TypeRef;
import com.streamsets.datacollector.client.model.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang.StringUtils;

public class StoreApi {
   private static final String DATA_COLLECTOR = "DATA_COLLECTOR";
   private ApiClient apiClient;

   public StoreApi() {
      this(Configuration.getDefaultApiClient());
   }

   public StoreApi(ApiClient apiClient) {
      this.apiClient = apiClient;
   }

   public ApiClient getApiClient() {
      return this.apiClient;
   }

   public void setApiClient(ApiClient apiClient) {
      this.apiClient = apiClient;
   }

   public PipelineConfigurationJson getPipelineInfo(String pipelineId, String rev, String get, Boolean attachment) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling getPipelineInfo");
      } else {
         String path = "/v1/pipeline/{pipelineId}".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         queryParams.addAll(this.apiClient.parameterToPairs("", "get", get));
         queryParams.addAll(this.apiClient.parameterToPairs("", "attachment", attachment));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<PipelineConfigurationJson>() {
         };
         return (PipelineConfigurationJson)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public PipelineConfigurationJson createPipeline(String pipelineId, String description, boolean autoGeneratePipelineId) throws ApiException {
      return this.createPipeline(pipelineId, description, autoGeneratePipelineId, "DATA_COLLECTOR");
   }

   public PipelineConfigurationJson createPipeline(String pipelineId, String description, boolean autoGeneratePipelineId, String pipelineType) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling createPipeline");
      } else {
         String path = "/v1/pipeline/{pipelineId}".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "description", description));
         queryParams.addAll(this.apiClient.parameterToPairs("", "autoGeneratePipelineId", autoGeneratePipelineId));
         queryParams.addAll(this.apiClient.parameterToPairs("", "pipelineType", pipelineType));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<PipelineConfigurationJson>() {
         };
         return (PipelineConfigurationJson)this.apiClient.invokeAPI(path, "PUT", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public PipelineFragmentEnvelopeJson createDraftPipelineFragment(String fragmentId, String description, List stageInstances) throws ApiException {
      return this.createDraftPipelineFragment(fragmentId, description, null, stageInstances);
   }

   public PipelineFragmentEnvelopeJson createDraftPipelineFragment(String fragmentId, String description, String executionMode, List stageInstances) throws ApiException {
      byte[] postBinaryBody = null;
      if (fragmentId == null) {
         throw new ApiException(400, "Missing the required parameter 'fragmentId' when calling createPipelineFragment");
      } else {
         String path = "/v1/fragment/{fragmentId}".replaceAll("\\{format\\}", "json").replaceAll("\\{fragmentId\\}", this.apiClient.escapeString(fragmentId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "description", description));
         queryParams.addAll(this.apiClient.parameterToPairs("", "draft", true));
         if (!StringUtils.isBlank(executionMode)) {
            queryParams.addAll(this.apiClient.parameterToPairs("", "executionMode", executionMode));
         }

         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<PipelineFragmentEnvelopeJson>() {
         };
         return (PipelineFragmentEnvelopeJson)this.apiClient.invokeAPI(path, "PUT", queryParams, stageInstances, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public PipelineEnvelopeJson createDraftPipeline(String pipelineId, String description, boolean autoGeneratePipelineId) throws ApiException {
      return this.createDraftPipeline(pipelineId, description, autoGeneratePipelineId, "DATA_COLLECTOR");
   }

   public PipelineEnvelopeJson createDraftPipeline(String pipelineId, String description, boolean autoGeneratePipelineId, String pipelineType) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling createPipeline");
      } else {
         String path = "/v1/pipeline/{pipelineId}".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "description", description));
         queryParams.addAll(this.apiClient.parameterToPairs("", "autoGeneratePipelineId", autoGeneratePipelineId));
         queryParams.addAll(this.apiClient.parameterToPairs("", "draft", true));
         queryParams.addAll(this.apiClient.parameterToPairs("", "pipelineType", pipelineType));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<PipelineEnvelopeJson>() {
         };
         return (PipelineEnvelopeJson)this.apiClient.invokeAPI(path, "PUT", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public PipelineConfigurationJson savePipeline(String pipelineId, PipelineConfigurationJson pipeline, String rev, String description) throws ApiException {
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling savePipeline");
      } else if (pipeline == null) {
         throw new ApiException(400, "Missing the required parameter 'pipeline' when calling savePipeline");
      } else {
         String path = "/v1/pipeline/{pipelineId}".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         queryParams.addAll(this.apiClient.parameterToPairs("", "description", description));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[]{"application/json"};
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<PipelineConfigurationJson>() {
         };
         return (PipelineConfigurationJson)this.apiClient.invokeAPI(path, "POST", queryParams, pipeline, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public void deletePipeline(String pipelineId) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling deletePipeline");
      } else {
         String path = "/v1/pipeline/{pipelineId}".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         this.apiClient.invokeAPI(path, "DELETE", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, null);
      }
   }

   public RuleDefinitionsJson getPipelineRules(String pipelineId, String rev) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling getPipelineRules");
      } else {
         String path = "/v1/pipeline/{pipelineId}/rules".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<RuleDefinitionsJson>() {
         };
         return (RuleDefinitionsJson)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public RuleDefinitionsJson savePipelineRules(String pipelineId, RuleDefinitionsJson pipeline, String rev) throws ApiException {
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling savePipelineRules");
      } else if (pipeline == null) {
         throw new ApiException(400, "Missing the required parameter 'pipeline' when calling savePipelineRules");
      } else {
         String path = "/v1/pipeline/{pipelineId}/rules".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<RuleDefinitionsJson>() {
         };
         return (RuleDefinitionsJson)this.apiClient.invokeAPI(path, "POST", queryParams, pipeline, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public List<PipelineInfoJson> getPipelines(String filterText, String label, int offset, int len, PipelineOrderByFields orderBy, Order order, boolean includeStatus) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      String path = "/v1/pipelines".replaceAll("\\{format\\}", "json");
      List queryParams = new ArrayList();
      Map headerParams = new HashMap();
      Map formParams = new HashMap();
      queryParams.addAll(this.apiClient.parameterToPairs("", "filterText", filterText));
      queryParams.addAll(this.apiClient.parameterToPairs("", "label", label));
      queryParams.addAll(this.apiClient.parameterToPairs("", "offset", offset));
      queryParams.addAll(this.apiClient.parameterToPairs("", "len", len));
      queryParams.addAll(this.apiClient.parameterToPairs("", "orderBy", orderBy));
      queryParams.addAll(this.apiClient.parameterToPairs("", "order", order));
      String[] accepts = new String[]{"application/json"};
      String accept = this.apiClient.selectHeaderAccept(accepts);
      String[] contentTypes = new String[0];
      String contentType = this.apiClient.selectHeaderContentType(contentTypes);
      String[] authNames = new String[]{"basic"};
      TypeRef returnType = new TypeRef<List<PipelineInfoJson>>() {
      };
      return this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
   }

   public PipelineEnvelopeJson exportPipeline(String pipelineId, String rev, Boolean attachment, Boolean includeLibraryDefinitions, Boolean includePlainTextCredentials) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling getPipelineInfo");
      } else {
         String path = "/v1/pipeline/{pipelineId}/export".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         queryParams.addAll(this.apiClient.parameterToPairs("", "attachment", attachment));
         queryParams.addAll(this.apiClient.parameterToPairs("", "includeLibraryDefinitions", includeLibraryDefinitions));
         queryParams.addAll(this.apiClient.parameterToPairs("", "includePlainTextCredentials", includePlainTextCredentials));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<PipelineEnvelopeJson>() {
         };
         return (PipelineEnvelopeJson)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public PipelineEnvelopeJson importPipeline(String pipelineId, String rev, Boolean overwrite, Boolean autoGeneratePipelineId, boolean draft, boolean includeLibraryDefinitions, PipelineEnvelopeJson pipelineEnvelope) throws ApiException {
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling importPipeline");
      } else if (pipelineEnvelope == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineEnvelope' when calling importPipeline");
      } else {
         String path = "/v1/pipeline/{pipelineId}/import".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         queryParams.addAll(this.apiClient.parameterToPairs("", "overwrite", overwrite));
         queryParams.addAll(this.apiClient.parameterToPairs("", "autoGeneratePipelineId", autoGeneratePipelineId));
         queryParams.addAll(this.apiClient.parameterToPairs("", "draft", draft));
         queryParams.addAll(this.apiClient.parameterToPairs("", "includeLibraryDefinitions", includeLibraryDefinitions));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[]{"application/json"};
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<PipelineEnvelopeJson>() {
         };
         return (PipelineEnvelopeJson)this.apiClient.invokeAPI(path, "POST", queryParams, pipelineEnvelope, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public PipelineFragmentEnvelopeJson importPipelineFragment(String fragmentId, boolean draft, boolean includeLibraryDefinitions, PipelineFragmentEnvelopeJson fragmentEnvelope) throws ApiException {
      byte[] postBinaryBody = null;
      if (fragmentId == null) {
         throw new ApiException(400, "Missing the required parameter 'fragmentId' when calling importPipelineFragment");
      } else if (fragmentEnvelope == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineEnvelope' when calling importPipelineFragment");
      } else {
         String path = "/v1/fragment/{fragmentId}/import".replaceAll("\\{format\\}", "json").replaceAll("\\{fragmentId\\}", this.apiClient.escapeString(fragmentId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "draft", draft));
         queryParams.addAll(this.apiClient.parameterToPairs("", "includeLibraryDefinitions", includeLibraryDefinitions));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[]{"application/json"};
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<PipelineFragmentEnvelopeJson>() {
         };
         return this.apiClient.invokeAPI(path, "POST", queryParams, fragmentEnvelope, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public List deletePipelinesByFiltering(String filterText, String label) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      String path = "/v1/pipelines/deleteByFiltering".replaceAll("\\{format\\}", "json");
      List queryParams = new ArrayList();
      Map headerParams = new HashMap();
      Map formParams = new HashMap();
      queryParams.addAll(this.apiClient.parameterToPairs("", "filterText", filterText));
      queryParams.addAll(this.apiClient.parameterToPairs("", "label", label));
      String[] accepts = new String[]{"application/json"};
      String accept = this.apiClient.selectHeaderAccept(accepts);
      String[] contentTypes = new String[0];
      String contentType = this.apiClient.selectHeaderContentType(contentTypes);
      String[] authNames = new String[]{"basic"};
      TypeRef returnType = new TypeRef<List<String>>() {
      };
      return this.apiClient.invokeAPI(path, "POST", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
   }

   public DetachedStageConfigurationJson validateDetachedStage(DetachedStageConfigurationJson detachedStageConfigurationJson) throws ApiException {
      byte[] postBinaryBody = null;
      String path = "/v1/detachedstage";
      List queryParams = new ArrayList();
      Map headerParams = new HashMap();
      Map formParams = new HashMap();
      String[] accepts = new String[]{"application/json"};
      String accept = this.apiClient.selectHeaderAccept(accepts);
      String[] contentTypes = new String[0];
      String contentType = this.apiClient.selectHeaderContentType(contentTypes);
      String[] authNames = new String[]{"basic"};
      TypeRef returnType = new TypeRef<DetachedStageConfigurationJson>() {};

      return this.apiClient.invokeAPI(path, "POST", queryParams, detachedStageConfigurationJson, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
   }
}
