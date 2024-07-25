package com.streamsets.datacollector.client.api;

import com.streamsets.datacollector.client.ApiClient;
import com.streamsets.datacollector.client.ApiException;
import com.streamsets.datacollector.client.Configuration;
import com.streamsets.datacollector.client.TypeRef;
import com.streamsets.datacollector.client.model.DPMInfoJson;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SystemApi {
   private ApiClient apiClient;

   public SystemApi() {
      this(Configuration.getDefaultApiClient());
   }

   public SystemApi(ApiClient apiClient) {
      this.apiClient = apiClient;
   }

   public ApiClient getApiClient() {
      return this.apiClient;
   }

   public void setApiClient(ApiClient apiClient) {
      this.apiClient = apiClient;
   }

   public Map getConfiguration() throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      String path = "/v1/system/configuration".replaceAll("\\{format\\}", "json");
      List queryParams = new ArrayList();
      Map headerParams = new HashMap();
      Map formParams = new HashMap();
      String[] accepts = new String[]{"application/json"};
      String accept = this.apiClient.selectHeaderAccept(accepts);
      String[] contentTypes = new String[0];
      String contentType = this.apiClient.selectHeaderContentType(contentTypes);
      String[] authNames = new String[]{"basic"};
      TypeRef returnType = new TypeRef<Map<String, Object>>() {};

      return (Map)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
   }

   public Map getUIConfiguration() throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      String path = "/v1/system/configuration/ui".replaceAll("\\{format\\}", "json");
      List queryParams = new ArrayList();
      Map headerParams = new HashMap();
      Map formParams = new HashMap();
      String[] accepts = new String[]{"application/json"};
      String accept = this.apiClient.selectHeaderAccept(accepts);
      String[] contentTypes = new String[0];
      String contentType = this.apiClient.selectHeaderContentType(contentTypes);
      String[] authNames = new String[]{"basic"};
      TypeRef returnType = new TypeRef<Map<String, Object>>() {};

      return (Map)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
   }

   public Map getSDCDirectories() throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      String path = "/v1/system/directories".replaceAll("\\{format\\}", "json");
      List queryParams = new ArrayList();
      Map headerParams = new HashMap();
      Map formParams = new HashMap();
      String[] accepts = new String[]{"application/json"};
      String accept = this.apiClient.selectHeaderAccept(accepts);
      String[] contentTypes = new String[0];
      String contentType = this.apiClient.selectHeaderContentType(contentTypes);
      String[] authNames = new String[]{"basic"};
      TypeRef returnType = new TypeRef<Map<String, Object>>() {};

      return (Map)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
   }

   public Map getBuildInfo() throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      String path = "/v1/system/info".replaceAll("\\{format\\}", "json");
      List queryParams = new ArrayList();
      Map headerParams = new HashMap();
      Map formParams = new HashMap();
      String[] accepts = new String[]{"application/json"};
      String accept = this.apiClient.selectHeaderAccept(accepts);
      String[] contentTypes = new String[0];
      String contentType = this.apiClient.selectHeaderContentType(contentTypes);
      String[] authNames = new String[]{"basic"};
      TypeRef returnType = new TypeRef<Map<String, Object>>() {};

      return (Map)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
   }

   public Map getUserInfo() throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      String path = "/v1/system/info/currentUser".replaceAll("\\{format\\}", "json");
      List queryParams = new ArrayList();
      Map headerParams = new HashMap();
      Map formParams = new HashMap();
      String[] accepts = new String[]{"application/json"};
      String accept = this.apiClient.selectHeaderAccept(accepts);
      String[] contentTypes = new String[0];
      String contentType = this.apiClient.selectHeaderContentType(contentTypes);
      String[] authNames = new String[]{"basic"};
      TypeRef returnType = new TypeRef<Map<String, Object>>() {};

      return (Map)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
   }

   public Map getServerTime() throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      String path = "/v1/system/info/serverTime".replaceAll("\\{format\\}", "json");
      List queryParams = new ArrayList();
      Map headerParams = new HashMap();
      Map formParams = new HashMap();
      String[] accepts = new String[]{"application/json"};
      String accept = this.apiClient.selectHeaderAccept(accepts);
      String[] contentTypes = new String[0];
      String contentType = this.apiClient.selectHeaderContentType(contentTypes);
      String[] authNames = new String[]{"basic"};
      TypeRef returnType = new TypeRef<Map<String, Object>>() {};

      return (Map)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
   }

   public Map getStats() throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      String path = "/v1/system/stats".replaceAll("\\{format\\}", "json");
      List queryParams = new ArrayList();
      Map headerParams = new HashMap();
      Map formParams = new HashMap();
      String[] accepts = new String[]{"application/json"};
      String accept = this.apiClient.selectHeaderAccept(accepts);
      String[] contentTypes = new String[0];
      String contentType = this.apiClient.selectHeaderContentType(contentTypes);
      String[] authNames = new String[]{"basic"};
      TypeRef returnType = new TypeRef<Map<String, Object>>() {};

      return (Map)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
   }

   public void currentLog(Long endingOffset) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      String path = "/v1/system/logs".replaceAll("\\{format\\}", "json");
      List queryParams = new ArrayList();
      Map headerParams = new HashMap();
      Map formParams = new HashMap();
      queryParams.addAll(this.apiClient.parameterToPairs("", "endingOffset", endingOffset));
      String[] accepts = new String[]{"text/plain"};
      String accept = this.apiClient.selectHeaderAccept(accepts);
      String[] contentTypes = new String[0];
      String contentType = this.apiClient.selectHeaderContentType(contentTypes);
      String[] authNames = new String[0];
      this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, null);
   }

   public List listLogFiles() throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      String path = "/v1/system/logs/files".replaceAll("\\{format\\}", "json");
      List queryParams = new ArrayList();
      Map headerParams = new HashMap();
      Map formParams = new HashMap();
      String[] accepts = new String[]{"application/json"};
      String accept = this.apiClient.selectHeaderAccept(accepts);
      String[] contentTypes = new String[0];
      String contentType = this.apiClient.selectHeaderContentType(contentTypes);
      String[] authNames = new String[]{"basic"};
      TypeRef returnType = new TypeRef<List<Map<String, Object>>>() {};

      return (List)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
   }

   public String getLogFile(String logName, Boolean attachment) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (logName == null) {
         throw new ApiException(400, "Missing the required parameter 'logName' when calling getLogFile");
      } else {
         String path = "/v1/system/logs/files/{logName}".replaceAll("\\{format\\}", "json").replaceAll("\\{logName\\}", this.apiClient.escapeString(logName.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         queryParams.addAll(this.apiClient.parameterToPairs("", "attachment", attachment));
         String[] accepts = new String[]{"text/plain"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<String>() {};

         return (String)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public void shutdown() throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      String path = "/v1/system/shutdown".replaceAll("\\{format\\}", "json");
      List queryParams = new ArrayList();
      Map headerParams = new HashMap();
      Map formParams = new HashMap();
      String[] accepts = new String[]{"application/json"};
      String accept = this.apiClient.selectHeaderAccept(accepts);
      String[] contentTypes = new String[0];
      String contentType = this.apiClient.selectHeaderContentType(contentTypes);
      String[] authNames = new String[]{"basic"};
      this.apiClient.invokeAPI(path, "POST", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, null);
   }

   public List getThreadsDump() throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      String path = "/v1/system/threads".replaceAll("\\{format\\}", "json");
      List queryParams = new ArrayList();
      Map headerParams = new HashMap();
      Map formParams = new HashMap();
      String[] accepts = new String[]{"application/json"};
      String accept = this.apiClient.selectHeaderAccept(accepts);
      String[] contentTypes = new String[0];
      String contentType = this.apiClient.selectHeaderContentType(contentTypes);
      String[] authNames = new String[]{"basic"};
      TypeRef returnType = new TypeRef<List<Map<String, Object>>>() {};

      return (List)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
   }

   public String enableDPM(DPMInfoJson dpmInfo) throws ApiException {
      byte[] postBinaryBody = null;
      if (dpmInfo == null) {
         throw new ApiException(400, "Missing the required parameter 'dpmInfo' when calling enableDPM");
      } else {
         String path = "/v1/system/enableDPM".replaceAll("\\{format\\}", "json");
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         String[] accepts = new String[]{"application/json"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<String>() {
         };
         return (String)this.apiClient.invokeAPI(path, "POST", queryParams, dpmInfo, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }

   public void disableDPM() throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      String path = "/v1/system/disableDPM".replaceAll("\\{format\\}", "json");
      List queryParams = new ArrayList();
      Map headerParams = new HashMap();
      Map formParams = new HashMap();
      String[] accepts = new String[]{"application/json"};
      String accept = this.apiClient.selectHeaderAccept(accepts);
      String[] contentTypes = new String[0];
      String contentType = this.apiClient.selectHeaderContentType(contentTypes);
      String[] authNames = new String[]{"basic"};
      this.apiClient.invokeAPI(path, "POST", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, null);
   }
}
