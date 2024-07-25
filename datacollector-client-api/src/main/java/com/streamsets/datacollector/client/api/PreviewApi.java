package com.streamsets.datacollector.client.api;

import com.streamsets.datacollector.client.ApiClient;
import com.streamsets.datacollector.client.ApiException;
import com.streamsets.datacollector.client.Configuration;
import com.streamsets.datacollector.client.TypeRef;
import com.streamsets.datacollector.client.model.PreviewInfoJson;
import com.streamsets.datacollector.client.model.PreviewOutputJson;
import com.streamsets.datacollector.client.model.RawPreview;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PreviewApi {
   private ApiClient apiClient;

   public PreviewApi() {
      this(Configuration.getDefaultApiClient());
   }

   public PreviewApi(ApiClient apiClient) {
      this.apiClient = apiClient;
   }

   public ApiClient getApiClient() {
      return this.apiClient;
   }

   public void setApiClient(ApiClient apiClient) {
      this.apiClient = apiClient;
   }

   public PreviewInfoJson previewWithOverride(String pipelineId, List stageOutputsToOverrideJson, String rev, Integer batchSize, Integer batches, Boolean skipTargets, String endStage, Long timeout) throws ApiException {
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling previewWithOverride");
      } else if (stageOutputsToOverrideJson == null) {
         throw new ApiException(400, "Missing the required parameter 'stageOutputsToOverrideJson' when calling previewWithOverride");
      } else {
         String path = "/v1/pipeline/{pipelineId}/preview".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         queryParams.addAll(this.apiClient.parameterToPairs("", "batchSize", batchSize));
         queryParams.addAll(this.apiClient.parameterToPairs("", "batches", batches));
         queryParams.addAll(this.apiClient.parameterToPairs("", "skipTargets", skipTargets));
         queryParams.addAll(this.apiClient.parameterToPairs("", "endStage", endStage));
         queryParams.addAll(this.apiClient.parameterToPairs("", "timeout", timeout));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<PreviewInfoJson>() {
         };
         return (PreviewInfoJson)this.apiClient.invokeAPI(path, "POST", queryParams, stageOutputsToOverrideJson, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public PreviewOutputJson getPreviewData(String pipelineId, String previewerId) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling getPreviewData");
      } else if (previewerId == null) {
         throw new ApiException(400, "Missing the required parameter 'previewerId' when calling getPreviewData");
      } else {
         String path = "/v1/pipeline/{pipelineId}/preview/{previewerId}".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString())).replaceAll("\\{previewerId\\}", this.apiClient.escapeString(previewerId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<PreviewOutputJson>() {
         };
         return (PreviewOutputJson)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public PreviewInfoJson stopPreview(String pipelineId, String previewerId) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling stopPreview");
      } else if (previewerId == null) {
         throw new ApiException(400, "Missing the required parameter 'previewerId' when calling stopPreview");
      } else {
         String path = "/v1/pipeline/{pipelineId}/preview/{previewerId}".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString())).replaceAll("\\{previewerId\\}", this.apiClient.escapeString(previewerId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<PreviewInfoJson>() {
         };
         return (PreviewInfoJson)this.apiClient.invokeAPI(path, "DELETE", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public PreviewInfoJson getPreviewStatus(String pipelineId, String previewerId) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling getPreviewStatus");
      } else if (previewerId == null) {
         throw new ApiException(400, "Missing the required parameter 'previewerId' when calling getPreviewStatus");
      } else {
         String path = "/v1/pipeline/{pipelineId}/preview/{previewerId}/status".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString())).replaceAll("\\{previewerId\\}", this.apiClient.escapeString(previewerId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<PreviewInfoJson>() {
         };
         return (PreviewInfoJson)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public RawPreview rawSourcePreview(String pipelineId, String rev) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling rawSourcePreview");
      } else {
         String path = "/v1/pipeline/{pipelineId}/rawSourcePreview".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<RawPreview>() {
         };
         return (RawPreview)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public PreviewInfoJson validateConfigs(String pipelineId, String rev, Long timeout) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling validateConfigs");
      } else {
         String path = "/v1/pipeline/{pipelineId}/validate".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         queryParams.addAll(this.apiClient.parameterToPairs("", "timeout", timeout));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<PreviewInfoJson>() {
         };
         return (PreviewInfoJson)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }
}
