package com.streamsets.datacollector.client.api;

import com.streamsets.datacollector.client.ApiClient;
import com.streamsets.datacollector.client.ApiException;
import com.streamsets.datacollector.client.Configuration;
import com.streamsets.datacollector.client.TypeRef;
import com.streamsets.datacollector.client.model.*;
import org.apache.commons.lang.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FragmentStoreApi {
   private static final String DATA_COLLECTOR = "DATA_COLLECTOR";
   private ApiClient apiClient;

   public FragmentStoreApi() {
      this(Configuration.getDefaultApiClient());
   }

   public FragmentStoreApi(ApiClient apiClient) {
      this.apiClient = apiClient;
   }

   public ApiClient getApiClient() {
      return this.apiClient;
   }

   public void setApiClient(ApiClient apiClient) {
      this.apiClient = apiClient;
   }

   public PipelineFragmentConfigurationJson getPipelineFragmentInfo(String fragmentId, String rev, String get, Boolean attachment) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (fragmentId == null) {
         throw new ApiException(400, "Missing the required parameter 'fragmentId' when calling getPipelineFragmentInfo");
      } else {
         String path = "/v1/fragment/{fragmentId}".replaceAll("\\{format\\}", "json").replaceAll("\\{fragmentId\\}", this.apiClient.escapeString(fragmentId.toString()));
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
         TypeRef returnType = new TypeRef<PipelineFragmentConfigurationJson>() {
         };
         return this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public PipelineFragmentConfigurationJson createPipelineFragment(String fragmentId, String description, boolean autoGeneratefragmentId) throws ApiException {
      return this.createPipelineFragment(fragmentId, description, autoGeneratefragmentId, "DATA_COLLECTOR");
   }

   public PipelineFragmentConfigurationJson createPipelineFragment(String fragmentId, String description, boolean autoGeneratefragmentId, String PipelineFragmentType) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (fragmentId == null) {
         throw new ApiException(400, "Missing the required parameter 'fragmentId' when calling createPipelineFragment");
      } else {
         String path = "/v1/fragment/{fragmentId}".replaceAll("\\{format\\}", "json").replaceAll("\\{fragmentId\\}", this.apiClient.escapeString(fragmentId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "description", description));
         queryParams.addAll(this.apiClient.parameterToPairs("", "autoGeneratefragmentId", autoGeneratefragmentId));
         queryParams.addAll(this.apiClient.parameterToPairs("", "PipelineFragmentType", PipelineFragmentType));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<PipelineFragmentConfigurationJson>() {
         };
         return this.apiClient.invokeAPI(path, "PUT", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }
//
//   public PipelineFragmentEnvelopeJson createDraftPipelineFragment(String fragmentId, String description, List stageInstances) throws ApiException {
//      return this.createDraftPipelineFragment(fragmentId, description, null, stageInstances);
//   }
//
//   public PipelineFragmentEnvelopeJson createDraftPipelineFragment(String fragmentId, String description, String executionMode, List stageInstances) throws ApiException {
//      byte[] postBinaryBody = null;
//      if (fragmentId == null) {
//         throw new ApiException(400, "Missing the required parameter 'fragmentId' when calling createPipelineFragment");
//      } else {
//         String path = "/v1/fragment/{fragmentId}".replaceAll("\\{format\\}", "json").replaceAll("\\{fragmentId\\}", this.apiClient.escapeString(fragmentId.toString()));
//         List queryParams = new ArrayList();
//         Map headerParams = new HashMap();
//         Map formParams = new HashMap();
//         queryParams.addAll(this.apiClient.parameterToPairs("", "description", description));
//         queryParams.addAll(this.apiClient.parameterToPairs("", "draft", true));
//         if (!StringUtils.isBlank(executionMode)) {
//            queryParams.addAll(this.apiClient.parameterToPairs("", "executionMode", executionMode));
//         }
//
//         String[] accepts = new String[]{"application/json"};
//         String accept = this.apiClient.selectHeaderAccept(accepts);
//         String[] contentTypes = new String[0];
//         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
//         String[] authNames = new String[]{"basic"};
//         TypeRef returnType = new TypeRef() {
//         };
//         return (PipelineFragmentEnvelopeJson)this.apiClient.invokeAPI(path, "PUT", queryParams, stageInstances, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
//      }
//   }

   public PipelineFragmentEnvelopeJson createDraftPipelineFragment(String fragmentId, String description, boolean autoGeneratefragmentId) throws ApiException {
      return this.createDraftPipelineFragment(fragmentId, description, autoGeneratefragmentId, "DATA_COLLECTOR");
   }

   public PipelineFragmentEnvelopeJson createDraftPipelineFragment(String fragmentId, String description, boolean autoGeneratefragmentId, String PipelineFragmentType) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (fragmentId == null) {
         throw new ApiException(400, "Missing the required parameter 'fragmentId' when calling createPipelineFragment");
      } else {
         String path = "/v1/fragment/{fragmentId}".replaceAll("\\{format\\}", "json").replaceAll("\\{fragmentId\\}", this.apiClient.escapeString(fragmentId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "description", description));
         queryParams.addAll(this.apiClient.parameterToPairs("", "autoGeneratefragmentId", autoGeneratefragmentId));
         queryParams.addAll(this.apiClient.parameterToPairs("", "draft", true));
         queryParams.addAll(this.apiClient.parameterToPairs("", "PipelineFragmentType", PipelineFragmentType));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<PipelineFragmentEnvelopeJson>() {
         };
         return this.apiClient.invokeAPI(path, "PUT", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public PipelineFragmentConfigurationJson savePipelineFragment(String fragmentId, PipelineFragmentConfigurationJson PipelineFragment, String rev, String description) throws ApiException {
      byte[] postBinaryBody = null;
      if (fragmentId == null) {
         throw new ApiException(400, "Missing the required parameter 'fragmentId' when calling savePipelineFragment");
      } else if (PipelineFragment == null) {
         throw new ApiException(400, "Missing the required parameter 'PipelineFragment' when calling savePipelineFragment");
      } else {
         String path = "/v1/fragment/{fragmentId}".replaceAll("\\{format\\}", "json").replaceAll("\\{fragmentId\\}", this.apiClient.escapeString(fragmentId.toString()));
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
         TypeRef returnType = new TypeRef<PipelineFragmentConfigurationJson>() {
         };
         return this.apiClient.invokeAPI(path, "POST", queryParams, PipelineFragment, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public void deletePipelineFragment(String fragmentId) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (fragmentId == null) {
         throw new ApiException(400, "Missing the required parameter 'fragmentId' when calling deletePipelineFragment");
      } else {
         String path = "/v1/fragment/{fragmentId}".replaceAll("\\{format\\}", "json").replaceAll("\\{fragmentId\\}", this.apiClient.escapeString(fragmentId.toString()));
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

   public RuleDefinitionsJson getPipelineFragmentRules(String fragmentId, String rev) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (fragmentId == null) {
         throw new ApiException(400, "Missing the required parameter 'fragmentId' when calling getPipelineFragmentRules");
      } else {
         String path = "/v1/fragment/{fragmentId}/rules".replaceAll("\\{format\\}", "json").replaceAll("\\{fragmentId\\}", this.apiClient.escapeString(fragmentId.toString()));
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
         return this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public RuleDefinitionsJson savePipelineFragmentRules(String fragmentId, RuleDefinitionsJson PipelineFragment, String rev) throws ApiException {
      byte[] postBinaryBody = null;
      if (fragmentId == null) {
         throw new ApiException(400, "Missing the required parameter 'fragmentId' when calling savePipelineFragmentRules");
      } else if (PipelineFragment == null) {
         throw new ApiException(400, "Missing the required parameter 'PipelineFragment' when calling savePipelineFragmentRules");
      } else {
         String path = "/v1/fragment/{fragmentId}/rules".replaceAll("\\{format\\}", "json").replaceAll("\\{fragmentId\\}", this.apiClient.escapeString(fragmentId.toString()));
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
         return this.apiClient.invokeAPI(path, "POST", queryParams, PipelineFragment, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public List getPipelineFragments(String filterText, String label, int offset, int len, PipelineOrderByFields orderBy, Order order, boolean includeStatus) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      String path = "/v1/fragments".replaceAll("\\{format\\}", "json");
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

   public PipelineFragmentEnvelopeJson exportPipelineFragment(String fragmentId, String rev, Boolean attachment, Boolean includeLibraryDefinitions, Boolean includePlainTextCredentials) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (fragmentId == null) {
         throw new ApiException(400, "Missing the required parameter 'fragmentId' when calling getPipelineFragmentInfo");
      } else {
         String path = "/v1/fragment/{fragmentId}/export".replaceAll("\\{format\\}", "json").replaceAll("\\{fragmentId\\}", this.apiClient.escapeString(fragmentId.toString()));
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
         TypeRef returnType = new TypeRef<PipelineFragmentEnvelopeJson>() {
         };
         return this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public PipelineFragmentEnvelopeJson importPipelineFragment(String fragmentId, String rev, Boolean overwrite, Boolean autoGeneratefragmentId, boolean draft, boolean includeLibraryDefinitions, PipelineFragmentEnvelopeJson PipelineFragmentEnvelope) throws ApiException {
      byte[] postBinaryBody = null;
      if (fragmentId == null) {
         throw new ApiException(400, "Missing the required parameter 'fragmentId' when calling importPipelineFragment");
      } else if (PipelineFragmentEnvelope == null) {
         throw new ApiException(400, "Missing the required parameter 'PipelineFragmentEnvelope' when calling importPipelineFragment");
      } else {
         String path = "/v1/fragment/{fragmentId}/import".replaceAll("\\{format\\}", "json").replaceAll("\\{fragmentId\\}", this.apiClient.escapeString(fragmentId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         queryParams.addAll(this.apiClient.parameterToPairs("", "overwrite", overwrite));
         queryParams.addAll(this.apiClient.parameterToPairs("", "autoGeneratefragmentId", autoGeneratefragmentId));
         queryParams.addAll(this.apiClient.parameterToPairs("", "draft", draft));
         queryParams.addAll(this.apiClient.parameterToPairs("", "includeLibraryDefinitions", includeLibraryDefinitions));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[]{"application/json"};
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<PipelineFragmentEnvelopeJson>() {
         };
         return this.apiClient.invokeAPI(path, "POST", queryParams, PipelineFragmentEnvelope, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public List deletePipelineFragmentsByFiltering(String filterText, String label) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      String path = "/v1/fragments/deleteByFiltering".replaceAll("\\{format\\}", "json");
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
      TypeRef returnType = new TypeRef<DetachedStageConfigurationJson>() {
      };
      return this.apiClient.invokeAPI(path, "POST", queryParams, detachedStageConfigurationJson, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
   }
}
