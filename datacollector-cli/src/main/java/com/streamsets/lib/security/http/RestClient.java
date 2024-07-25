package com.streamsets.lib.security.http;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.annotations.VisibleForTesting;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class RestClient {
   @VisibleForTesting
   static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
   static final String CONTENT_TYPE = "content-type";
   static final String ACCEPT = "accept";
   static final String APPLICATION_JSON = "application/json";
   @VisibleForTesting
   String baseUrl;
   final Map headers;
   final Map queryParams;
   final String path;
   final boolean json;
   final int timeoutMillis;
   final ObjectMapper jsonMapper;
   HttpURLConnection conn;

   public static Builder builder(String baseUrl) {
      return (new Builder()).baseUrl(baseUrl);
   }

   Map deepCopy(Map map) {
      Map copy = new HashMap();
      Iterator var3 = map.entrySet().iterator();

      while(var3.hasNext()) {
         Map.Entry entry = (Map.Entry)var3.next();
         copy.put((String)entry.getKey(), new ArrayList((Collection)entry.getValue()));
      }

      return copy;
   }

   private RestClient(String name, String baseUrl, String path, String componentId, String appAuthToken, boolean csrf, boolean json, Map headers, Map queryParams, int timeoutMillis, ObjectMapper jsonMapper) throws IOException {
      this.baseUrl = baseUrl;
      this.path = path;
      this.headers = this.deepCopy(headers);
      if (csrf && !this.headers.containsKey("X-Requested-By".toLowerCase())) {
         this.headers.put("X-Requested-By".toLowerCase(), Collections.singletonList(name));
      }

      this.json = json;
      if (json && !this.headers.containsKey("content-type")) {
         this.headers.put("content-type".toLowerCase(), Collections.singletonList("application/json"));
         this.headers.put("accept", Collections.singletonList("application/json"));
      }

      if (componentId != null && appAuthToken != null) {
         this.headers.put("X-SS-App-Component-Id".toLowerCase(), Collections.singletonList(componentId));
         this.headers.put("X-SS-App-Auth-Token".toLowerCase(), Collections.singletonList(appAuthToken));
      }

      this.queryParams = this.deepCopy(queryParams);
      this.timeoutMillis = timeoutMillis;
      this.jsonMapper = jsonMapper;
      this.reset();
   }

   HttpURLConnection createConnection() throws IOException {
      URL url = new URL(this.baseUrl);
      if (this.path != null) {
         url = new URL(url, this.path);
      }

      if (!this.queryParams.isEmpty()) {
         StringBuilder sb = new StringBuilder();
         String separator = "?";
         Iterator var4 = this.queryParams.entrySet().iterator();

         while(var4.hasNext()) {
            Map.Entry param = (Map.Entry)var4.next();

            for(Iterator var6 = ((List)param.getValue()).iterator(); var6.hasNext(); separator = "&") {
               String value = (String)var6.next();
               sb.append(separator).append(URLEncoder.encode((String)param.getKey(), "UTF-8")).append("=").append(URLEncoder.encode(value, "UTF-8"));
            }
         }

         url = new URL(sb.insert(0, url.toExternalForm()).toString());
      }

      HttpURLConnection conn = (HttpURLConnection)url.openConnection();
      Iterator var9 = this.headers.entrySet().iterator();

      while(var9.hasNext()) {
         Map.Entry header = (Map.Entry)var9.next();
         Iterator var11 = ((List)header.getValue()).iterator();

         while(var11.hasNext()) {
            String value = (String)var11.next();
            conn.addRequestProperty((String)header.getKey(), value);
         }
      }

      conn.setConnectTimeout(this.timeoutMillis);
      conn.setReadTimeout(this.timeoutMillis);
      conn.setDefaultUseCaches(false);
      return conn;
   }

   public void reset() throws IOException {
      this.conn = this.createConnection();
   }

   public HttpURLConnection getConnection() {
      return this.conn;
   }

   Response doHttp(HttpURLConnection conn, String method, Object upload) throws IOException {
      conn.setRequestMethod(method);
      if (upload != null) {
         if (!this.json) {
            throw new IllegalStateException("Content type is not JSON, cannot upload data bean");
         }

         OutputStream outputStream = conn.getOutputStream();

         try {
            this.jsonMapper.writeValue(outputStream, upload);
         } catch (Throwable var8) {
            if (outputStream != null) {
               try {
                  outputStream.close();
               } catch (Throwable var7) {
                  var8.addSuppressed(var7);
               }
            }

            throw var8;
         }

         if (outputStream != null) {
            outputStream.close();
         }
      }

      return new Response(this.jsonMapper, conn);
   }

   public Response get() throws IOException {
      this.getConnection().setDoOutput(true);
      return this.doHttp(this.getConnection(), "GET", null);
   }

   public Response post(Object data) throws IOException {
      this.getConnection().setDoOutput(true);
      this.getConnection().setDoInput(true);
      return this.doHttp(this.getConnection(), "POST", data);
   }

   public Response put(Object data) throws IOException {
      this.getConnection().setDoOutput(true);
      this.getConnection().setDoInput(true);
      return this.doHttp(this.getConnection(), "PUT", data);
   }

   public Response delete() throws IOException {
      this.getConnection().setDoOutput(true);
      return this.doHttp(this.getConnection(), "DELETE", null);
   }

   public void resetBaseUrl(String baseUrl) throws IOException {
      this.baseUrl = baseUrl;
      this.reset();
   }

   // $FF: synthetic method
   RestClient(String x0, String x1, String x2, String x3, String x4, boolean x5, boolean x6, Map x7, Map x8, int x9, ObjectMapper x10, Object x11) throws IOException {
      this(x0, x1, x2, x3, x4, x5, x6, x7, x8, x9, x10);
   }

   static {
      OBJECT_MAPPER.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
   }

   public static class Builder {
      @VisibleForTesting
      String name;
      String baseUrl;
      String path;
      boolean csrf;
      boolean json;
      String componentId;
      String appAuthToken;
      Map headers;
      Map queryParams;
      int timeoutMillis;
      ObjectMapper jsonMapper;

      private Builder() {
         this.name = "RestClient";
         this.path = null;
         this.csrf = true;
         this.json = true;
         this.headers = new HashMap();
         this.queryParams = new HashMap();
         this.timeoutMillis = 30000;
         this.jsonMapper = RestClient.OBJECT_MAPPER;
      }

      public Builder baseUrl(String baseUrl) {
         this.baseUrl = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
         return this;
      }

      public Builder name(String name) {
         this.name = name;
         return this;
      }

      public Builder path(String path) {
         this.path = path;
         return this;
      }

      public Builder csrf(boolean csrf) {
         this.csrf = csrf;
         return this;
      }

      public Builder jsonMapper(ObjectMapper mapper) {
         this.jsonMapper = mapper;
         return this;
      }

      public Builder componentId(String componentId) {
         this.componentId = componentId;
         return this;
      }

      public Builder appAuthToken(String appAuthToken) {
         this.appAuthToken = appAuthToken;
         return this;
      }

      public Builder json(boolean json) {
         this.json = json;
         return this;
      }

      Builder map(Map map, String name, String value) {
         if (value == null) {
            map.remove(name);
         } else {
            List values = (List)map.get(name);
            if (values == null) {
               values = new ArrayList();
               map.put(name, values);
            }

            ((List)values).add(value);
         }

         return this;
      }

      public Builder header(String name, String value) {
         return this.map(this.headers, name.toLowerCase(), value);
      }

      public Builder queryParam(String name, String value) {
         return this.map(this.queryParams, name, value);
      }

      public Builder timeout(int timeoutMillis) {
         this.timeoutMillis = timeoutMillis;
         return this;
      }

      public RestClient build() throws IOException {
         return this.build(this.path, this.queryParams);
      }

      public RestClient build(String path) throws IOException {
         return this.build(path, this.queryParams);
      }

      public RestClient build(Map queryParams) throws IOException {
         return this.build(this.path, queryParams);
      }

      public RestClient build(String path, Map queryParams) throws IOException {
         return new RestClient(this.name, this.baseUrl, path, this.componentId, this.appAuthToken, this.csrf, this.json, this.headers, queryParams, this.timeoutMillis, this.jsonMapper);
      }

      // $FF: synthetic method
      Builder(Object x0) {
         this();
      }
   }

   public static class Response {
      @VisibleForTesting
      final ObjectMapper jsonMapper;
      final HttpURLConnection conn;

      Response(ObjectMapper jsonMapper, HttpURLConnection conn) {
         this.jsonMapper = jsonMapper;
         this.conn = conn;
      }

      public HttpURLConnection getConnection() {
         return this.conn;
      }

      public int getStatus() throws IOException {
         return this.conn.getResponseCode();
      }

      public String getContentType() {
         return this.conn.getContentType();
      }

      public boolean haveData() {
         return this.conn.getContentType() != null;
      }

      public boolean successful() throws IOException {
         return this.getStatus() >= 200 && this.getStatus() < 300;
      }

      public boolean isJson() {
         String contentType = this.conn.getContentType();
         return contentType != null && contentType.toLowerCase().trim().startsWith("application/json");
      }

      public String getHeader(String headerName) {
         return this.conn.getHeaderField(headerName);
      }

      public Map getHeaders() {
         return this.conn.getHeaderFields();
      }

      public InputStream getInputStream() throws IOException {
         return this.conn.getInputStream();
      }

      public <T> T getData(TypeReference<T> typeReference) throws IOException {
         InputStream inputStream = this.getInputStream();

         T var3;
         try {
            var3 = this.jsonMapper.readValue(inputStream, typeReference);
         } catch (Throwable var6) {
            if (inputStream != null) {
               try {
                  inputStream.close();
               } catch (Throwable var5) {
                  var6.addSuppressed(var5);
               }
            }

            throw var6;
         }

         if (inputStream != null) {
            inputStream.close();
         }

         return var3;
      }

      public Object getData(Class klass) throws IOException {
         if (this.isJson()) {
            InputStream inputStream = this.getInputStream();

            Object var3;
            try {
               var3 = this.jsonMapper.readValue(inputStream, klass);
            } catch (Throwable var6) {
               if (inputStream != null) {
                  try {
                     inputStream.close();
                  } catch (Throwable var5) {
                     var6.addSuppressed(var5);
                  }
               }

               throw var6;
            }

            if (inputStream != null) {
               inputStream.close();
            }

            return var3;
         } else {
            throw new IllegalStateException("Response is not application/json, is " + this.conn.getContentType());
         }
      }

      public Map getError() throws IOException {
         Object map;
         if (this.isJson()) {
            InputStream inputStream = this.conn.getErrorStream();

            try {
               map = (Map)this.jsonMapper.readValue(inputStream, Map.class);
            } catch (Throwable var6) {
               if (inputStream != null) {
                  try {
                     inputStream.close();
                  } catch (Throwable var5) {
                     var6.addSuppressed(var5);
                  }
               }

               throw var6;
            }

            if (inputStream != null) {
               inputStream.close();
            }
         } else {
            map = new HashMap();
            ((Map)map).put("message", this.conn.getResponseMessage());
         }

         return (Map)map;
      }
   }
}
