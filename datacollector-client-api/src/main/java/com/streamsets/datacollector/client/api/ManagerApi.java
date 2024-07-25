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

public class ManagerApi {
   private ApiClient apiClient;

   public ManagerApi() {
      this(Configuration.getDefaultApiClient());
   }

   public ManagerApi(ApiClient apiClient) {
      this.apiClient = apiClient;
   }

   public ApiClient getApiClient() {
      return this.apiClient;
   }

   public void setApiClient(ApiClient apiClient) {
      this.apiClient = apiClient;
   }

   public Boolean deleteAlert(String pipelineId, String rev, String alertId) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling deleteAlert");
      } else {
         String path = "/v1/pipeline/{pipelineId}/alerts".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         queryParams.addAll(this.apiClient.parameterToPairs("", "alertId", alertId));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<Boolean>() {};
         return (Boolean)this.apiClient.invokeAPI(path, "DELETE", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public List<ErrorMessageJson> getErrorMessages(String pipelineId, String rev, String stageInstanceName, Integer size) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling getErrorMessages");
      } else {
         String path = "/v1/pipeline/{pipelineId}/errorMessages".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         queryParams.addAll(this.apiClient.parameterToPairs("", "stageInstanceName", stageInstanceName));
         queryParams.addAll(this.apiClient.parameterToPairs("", "size", size));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<List<ErrorMessageJson>>() {};

         return (List<ErrorMessageJson>)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public List getErrorRecords(String pipelineId, String rev, String stageInstanceName, Integer size) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling getErrorRecords");
      } else {
         String path = "/v1/pipeline/{pipelineId}/errorRecords".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         queryParams.addAll(this.apiClient.parameterToPairs("", "stageInstanceName", stageInstanceName));
         queryParams.addAll(this.apiClient.parameterToPairs("", "size", size));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<List<RecordJson>>() {};
         return (List)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public List getHistory(String pipelineId, String rev, Boolean fromBeginning) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling getHistory");
      } else {
         String path = "/v1/pipeline/{pipelineId}/history".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         queryParams.addAll(this.apiClient.parameterToPairs("", "fromBeginning", fromBeginning));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<List<PipelineStateJson>>() {};
         return (List)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public void deleteHistory(String pipelineId, String rev) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling deleteHistory");
      } else {
         String path = "/v1/pipeline/{pipelineId}/history".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         this.apiClient.invokeAPI(path, "DELETE", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, null);
      }
   }

   public MetricRegistryJson getMetrics(String pipelineId, String rev) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling getMetrics");
      } else {
         String path = "/v1/pipeline/{pipelineId}/metrics".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<MetricRegistryJson>() {};
         return (MetricRegistryJson)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public void resetOffset(String pipelineId, String rev) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling resetOffset");
      } else {
         String path = "/v1/pipeline/{pipelineId}/resetOffset".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         this.apiClient.invokeAPI(path, "POST", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, null);
      }
   }

   public List getSampledRecords(String pipelineId, String rev, String sampleId, Integer sampleSize) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling getSampledRecords");
      } else {
         String path = "/v1/pipeline/{pipelineId}/sampledRecords".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         queryParams.addAll(this.apiClient.parameterToPairs("", "sampleId", sampleId));
         queryParams.addAll(this.apiClient.parameterToPairs("", "sampleSize", sampleSize));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<List<SampledRecordJson>>() {};
         return (List)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public SnapshotDataJson getSnapshot(String pipelineId, String snapshotName, String rev) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling getSnapshot");
      } else if (snapshotName == null) {
         throw new ApiException(400, "Missing the required parameter 'snapshotName' when calling getSnapshot");
      } else {
         String path = "/v1/pipeline/{pipelineId}/snapshot/{snapshotName}".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString())).replaceAll("\\{snapshotName\\}", this.apiClient.escapeString(snapshotName.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<SnapshotDataJson>() {};
         return (SnapshotDataJson)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public void captureSnapshot(String pipelineId, String snapshotName, String snapshotLabel, String rev, Integer batches, Integer batchSize) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling captureSnapshot");
      } else if (snapshotName == null) {
         throw new ApiException(400, "Missing the required parameter 'snapshotName' when calling captureSnapshot");
      } else {
         String path = "/v1/pipeline/{pipelineId}/snapshot/{snapshotName}".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString())).replaceAll("\\{snapshotName\\}", this.apiClient.escapeString(snapshotName.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "snapshotLabel", snapshotLabel));
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         queryParams.addAll(this.apiClient.parameterToPairs("", "batches", batches));
         queryParams.addAll(this.apiClient.parameterToPairs("", "batchSize", batchSize));
         String[] accepts = new String[0];
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         this.apiClient.invokeAPI(path, "PUT", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, null);
      }
   }

   public void deleteSnapshot(String pipelineId, String snapshotName, String rev) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling deleteSnapshot");
      } else if (snapshotName == null) {
         throw new ApiException(400, "Missing the required parameter 'snapshotName' when calling deleteSnapshot");
      } else {
         String path = "/v1/pipeline/{pipelineId}/snapshot/{snapshotName}".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString())).replaceAll("\\{snapshotName\\}", this.apiClient.escapeString(snapshotName.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         this.apiClient.invokeAPI(path, "DELETE", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, null);
      }
   }

   public SnapshotInfoJson getSnapshotStatus(String pipelineId, String snapshotName, String rev) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling getSnapshotStatus");
      } else if (snapshotName == null) {
         throw new ApiException(400, "Missing the required parameter 'snapshotName' when calling getSnapshotStatus");
      } else {
         String path = "/v1/pipeline/{pipelineId}/snapshot/{snapshotName}/status".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString())).replaceAll("\\{snapshotName\\}", this.apiClient.escapeString(snapshotName.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<SnapshotInfoJson>() {};
         return (SnapshotInfoJson)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public List getSnapshotsInfo(String pipelineId, String rev) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling getSnapshotsInfo");
      } else {
         String path = "/v1/pipeline/{pipelineId}/snapshots".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         String[] accepts = new String[0];
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<List<SnapshotInfoJson>>() {};
         return (List)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public PipelineStateJson startPipeline(String pipelineId, String rev, Map runtimeParameters) throws ApiException {
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling startPipeline");
      } else {
         String path = "/v1/pipeline/{pipelineId}/start".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<PipelineStateJson>() {};
         return (PipelineStateJson)this.apiClient.invokeAPI(path, "POST", queryParams, runtimeParameters, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public PipelineStateJson getPipelineStatus(String pipelineId, String rev) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling getPipelineStatus");
      } else {
         String path = "/v1/pipeline/{pipelineId}/status".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<PipelineStateJson>() {};
         return (PipelineStateJson)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public PipelineStateJson stopPipeline(String pipelineId, String rev) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling stopPipeline");
      } else {
         String path = "/v1/pipeline/{pipelineId}/stop".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<PipelineStateJson>() {};
         return (PipelineStateJson)this.apiClient.invokeAPI(path, "POST", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public PipelineStateJson forceStopPipeline(String pipelineId, String rev) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling stopPipeline");
      } else {
         String path = "/v1/pipeline/{pipelineId}/forceStop".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<PipelineStateJson>() {};
         return (PipelineStateJson)this.apiClient.invokeAPI(path, "POST", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public List getAllAlerts() throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      String path = "/v1/pipelines/alerts".replaceAll("\\{format\\}", "json");
      List queryParams = new ArrayList();
      Map headerParams = new HashMap();
      Map formParams = new HashMap();
      String[] accepts = new String[0];
      String accept = this.apiClient.selectHeaderAccept(accepts);
      String[] contentTypes = new String[0];
      String contentType = this.apiClient.selectHeaderContentType(contentTypes);
      String[] authNames = new String[]{"basic"};
      TypeRef returnType = new TypeRef<List<AlertInfoJson>>() {};
      return (List)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
   }

   public List getAllSnapshotsInfo() throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      String path = "/v1/pipelines/snapshots".replaceAll("\\{format\\}", "json");
      List queryParams = new ArrayList();
      Map headerParams = new HashMap();
      Map formParams = new HashMap();
      String[] accepts = new String[0];
      String accept = this.apiClient.selectHeaderAccept(accepts);
      String[] contentTypes = new String[0];
      String contentType = this.apiClient.selectHeaderContentType(contentTypes);
      String[] authNames = new String[]{"basic"};
      TypeRef returnType = new TypeRef<List<SnapshotInfoJson>>() {};
      return (List)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
   }

   public Map getAllPipelineStatus() throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      String path = "/v1/pipelines/status".replaceAll("\\{format\\}", "json");
      List queryParams = new ArrayList();
      Map headerParams = new HashMap();
      Map formParams = new HashMap();
      String[] accepts = new String[]{"application/json"};
      String accept = this.apiClient.selectHeaderAccept(accepts);
      String[] contentTypes = new String[0];
      String contentType = this.apiClient.selectHeaderContentType(contentTypes);
      String[] authNames = new String[]{"basic"};
      TypeRef returnType = new TypeRef<Map<String, PipelineStateJson>>() {};
      return (Map)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
   }

   public SourceOffsetJson getCommittedOffsets(String pipelineId, String rev) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling getCommittedOffsets");
      } else {
         String path = "/v1/pipeline/{pipelineId}/committedOffsets".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<SourceOffsetJson>() {};
         return (SourceOffsetJson)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public void updateCommittedOffsets(String pipelineId, String rev, SourceOffsetJson sourceOffset) throws ApiException {
      byte[] postBinaryBody = null;
      if (pipelineId == null) {
         throw new ApiException(400, "Missing the required parameter 'pipelineId' when calling updateCommittedOffsets");
      } else if (sourceOffset == null) {
         throw new ApiException(400, "Missing the required parameter 'sourceOffset' when calling updateCommittedOffsets");
      } else {
         String path = "/v1/pipeline/{pipelineId}/committedOffsets".replaceAll("\\{format\\}", "json").replaceAll("\\{pipelineId\\}", this.apiClient.escapeString(pipelineId.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "rev", rev));
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[]{"application/json"};
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         this.apiClient.invokeAPI(path, "POST", queryParams, sourceOffset, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, null);
      }
   }
}
