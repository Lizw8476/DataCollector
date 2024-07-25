package com.streamsets.datacollector.client.api;

import com.streamsets.datacollector.client.*;
import com.streamsets.datacollector.client.model.DefinitionsJson;
import com.streamsets.pipeline.api.HideStage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DefinitionsApi {
   private ApiClient apiClient;

   public DefinitionsApi() {
      this(Configuration.getDefaultApiClient());
   }

   public DefinitionsApi(ApiClient apiClient) {
      this.apiClient = apiClient;
   }

   public ApiClient getApiClient() {
      return this.apiClient;
   }

   public void setApiClient(ApiClient apiClient) {
      this.apiClient = apiClient;
   }

   /** @deprecated */
   @Deprecated
   public DefinitionsJson getDefinitions() throws ApiException {
      return this.getDefinitions((HideStage.Type)null);
   }

   public DefinitionsJson getDefinitions(HideStage.Type hideStage) throws ApiException {
      return this.getDefinitions(hideStage, 1);
   }

   public DefinitionsJson getDefinitions(HideStage.Type hideStage, int schemaVersion) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      String path = "/v1/definitions";
      List queryParams = new ArrayList();
      if (hideStage != null) {
         queryParams.add(new Pair("hideStage", hideStage.name()));
      }

      queryParams.add(new Pair("schemaVersion", String.valueOf(schemaVersion)));
      Map headerParams = new HashMap();
      Map formParams = new HashMap();
      String[] accepts = new String[]{"application/json"};
      String accept = this.apiClient.selectHeaderAccept(accepts);
      String[] contentTypes = new String[0];
      String contentType = this.apiClient.selectHeaderContentType(contentTypes);
      String[] authNames = new String[]{"basic"};
      TypeRef returnType = new TypeRef<DefinitionsJson>() {
      };
      return (DefinitionsJson)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
   }

   public Map<String, Object> getHelpRefs() throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      String path = "/v1/definitions/helpref".replaceAll("\\{format\\}", "json");
      List queryParams = new ArrayList();
      Map headerParams = new HashMap();
      Map formParams = new HashMap();
      String[] accepts = new String[]{"application/json"};
      String accept = this.apiClient.selectHeaderAccept(accepts);
      String[] contentTypes = new String[0];
      String contentType = this.apiClient.selectHeaderContentType(contentTypes);
      String[] authNames = new String[]{"basic"};
      TypeRef returnType = new TypeRef<Map<String, Object>>() {
      };
      return (Map<String, Object>)this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
   }

   public Object getIcon(String library, String stageName) throws ApiException {
      Object postBody = null;
      byte[] postBinaryBody = null;
      if (library == null) {
         throw new ApiException(400, "Missing the required parameter 'library' when calling getIcon");
      } else if (stageName == null) {
         throw new ApiException(400, "Missing the required parameter 'stageName' when calling getIcon");
      } else {
         String path = "/v1/definitions/stages/{library}/{stageName}/icon".replaceAll("\\{format\\}", "json").replaceAll("\\{library\\}", this.apiClient.escapeString(library.toString())).replaceAll("\\{stageName\\}", this.apiClient.escapeString(stageName.toString()));
         List queryParams = new ArrayList();
         Map headerParams = new HashMap();
         Map formParams = new HashMap();
         String[] accepts = new String[]{"image/svg+xml", "image/png"};
         String accept = this.apiClient.selectHeaderAccept(accepts);
         String[] contentTypes = new String[0];
         String contentType = this.apiClient.selectHeaderContentType(contentTypes);
         String[] authNames = new String[]{"basic"};
         TypeRef returnType = new TypeRef<Object>() {
         };
         return this.apiClient.invokeAPI(path, "GET", queryParams, postBody, (byte[])postBinaryBody, headerParams, formParams, accept, contentType, authNames, returnType);
      }
   }
}
