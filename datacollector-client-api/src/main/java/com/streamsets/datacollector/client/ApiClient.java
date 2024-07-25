package com.streamsets.datacollector.client;

import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.client.auth.Authentication;
import com.streamsets.datacollector.client.auth.HttpBasicAuth;
import com.streamsets.datacollector.client.auth.HttpDPMAppAuth;
import com.streamsets.datacollector.client.auth.HttpDPMAuth;
import com.streamsets.datacollector.client.auth.HttpDigestAuth;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.net.ssl.SSLContext;
import javax.ws.rs.client.Client;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.Entity;
import javax.ws.rs.client.Invocation;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.Feature;
import javax.ws.rs.core.MultivaluedMap;
import javax.ws.rs.core.Response;
import org.glassfish.jersey.client.ClientConfig;
import org.glassfish.jersey.client.filter.CsrfProtectionFilter;
import org.glassfish.jersey.logging.LoggingFeature;

public class ApiClient {
   private Map hostMap;
   private Map defaultHeaderMap;
   private boolean debugging;
   private String basePath;
   private JSON json;
   private SSLContext sslContext;
   private final Authentication authentication;
   private int statusCode;
   private MultivaluedMap responseHeaders;
   private DateFormat dateFormat;

   public ApiClient() {
      this("basic");
   }

   public ApiClient(String authType) {
      this.hostMap = new HashMap();
      this.defaultHeaderMap = new HashMap();
      this.debugging = false;
      this.basePath = "https://localhost/rest";
      this.json = new JSON();
      this.sslContext = null;
      this.dateFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ");
      this.dateFormat.setTimeZone(TimeZone.getTimeZone("UTC"));
      this.setUserAgent("Java-Swagger");
      switch (authType) {
         case "basic":
         case "form":
            this.authentication = new HttpBasicAuth();
            break;
         case "digest":
            this.authentication = new HttpDigestAuth();
            break;
         case "dpm":
            this.authentication = new HttpDPMAuth();
            break;
         case "dpm_app":
            this.authentication = new HttpDPMAppAuth();
            break;
         default:
            this.authentication = null;
      }

   }

   @VisibleForTesting
   Authentication getAuthentication() {
      return this.authentication;
   }

   public String getBasePath() {
      return this.basePath;
   }

   public ApiClient setBasePath(String basePath) {
      this.basePath = basePath;
      return this;
   }

   public int getStatusCode() {
      return this.statusCode;
   }

   public MultivaluedMap getResponseHeaders() {
      return this.responseHeaders;
   }

   public ApiClient setUsername(String username) {
      if (this.authentication != null) {
         this.authentication.setUsername(username);
      }

      return this;
   }

   public ApiClient setPassword(String password) {
      if (this.authentication != null) {
         this.authentication.setPassword(password);
      }

      return this;
   }

   public ApiClient setComponentId(String componentId) {
      Utils.checkNotNull(this.authentication, "authentication");
      this.authentication.setAuthHeader("X-SS-App-Component-Id", componentId);
      return this;
   }

   public ApiClient setAppAuthToken(String appAuthToken) {
      Utils.checkNotNull(this.authentication, "authentication");
      this.authentication.setAuthHeader("X-SS-App-Auth-Token", appAuthToken);
      return this;
   }

   public ApiClient setRequestedBy(String requestedBy) {
      Utils.checkNotNull(this.authentication, "authentication");
      this.authentication.setAuthHeader("X-Requested-By", requestedBy);
      return this;
   }

   public ApiClient setDPMBaseURL(String dpmBaseURL) {
      if (dpmBaseURL != null && this.authentication != null) {
         this.authentication.setDPMBaseURL(dpmBaseURL);
      }

      return this;
   }

   public ApiClient setUserAgent(String userAgent) {
      this.addDefaultHeader("User-Agent", userAgent);
      return this;
   }

   public ApiClient addDefaultHeader(String key, String value) {
      this.defaultHeaderMap.put(key, value);
      return this;
   }

   public boolean isDebugging() {
      return this.debugging;
   }

   public ApiClient setDebugging(boolean debugging) {
      this.debugging = debugging;
      return this;
   }

   public DateFormat getDateFormat() {
      return this.dateFormat;
   }

   public ApiClient getDateFormat(DateFormat dateFormat) {
      this.dateFormat = dateFormat;
      return this;
   }

   public Date parseDate(String str) {
      try {
         return this.dateFormat.parse(str);
      } catch (ParseException var3) {
         throw new RuntimeException(var3);
      }
   }

   public String formatDate(Date date) {
      return this.dateFormat.format(date);
   }

   public String parameterToString(Object param) {
      if (param == null) {
         return "";
      } else if (param instanceof Date) {
         return this.formatDate((Date)param);
      } else if (param instanceof Collection) {
         StringBuilder b = new StringBuilder();

         Object o;
         for(Iterator var3 = ((Collection)param).iterator(); var3.hasNext(); b.append(String.valueOf(o))) {
            o = var3.next();
            if (b.length() > 0) {
               b.append(",");
            }
         }

         return b.toString();
      } else {
         return String.valueOf(param);
      }
   }

   public List parameterToPairs(String collectionFormat, String name, Object value) {
      List params = new ArrayList();
      if (name != null && !name.isEmpty() && value != null) {
         Collection valueCollection = null;
         if (value instanceof Collection) {
            valueCollection = (Collection)value;
            if (valueCollection.isEmpty()) {
               return params;
            } else {
               collectionFormat = collectionFormat != null && !collectionFormat.isEmpty() ? collectionFormat : "csv";
               if (collectionFormat.equals("multi")) {
                  Iterator var11 = valueCollection.iterator();

                  while(var11.hasNext()) {
                     Object item = var11.next();
                     params.add(new Pair(name, this.parameterToString(item)));
                  }

                  return params;
               } else {
                  String delimiter = ",";
                  if (collectionFormat.equals("csv")) {
                     delimiter = ",";
                  } else if (collectionFormat.equals("ssv")) {
                     delimiter = " ";
                  } else if (collectionFormat.equals("tsv")) {
                     delimiter = "\t";
                  } else if (collectionFormat.equals("pipes")) {
                     delimiter = "|";
                  }

                  StringBuilder sb = new StringBuilder();
                  Iterator var8 = valueCollection.iterator();

                  while(var8.hasNext()) {
                     Object item = var8.next();
                     sb.append(delimiter);
                     sb.append(this.parameterToString(item));
                  }

                  params.add(new Pair(name, sb.substring(1)));
                  return params;
               }
            }
         } else {
            params.add(new Pair(name, this.parameterToString(value)));
            return params;
         }
      } else {
         return params;
      }
   }

   public String selectHeaderAccept(String[] accepts) {
      if (accepts.length == 0) {
         return null;
      } else {
         return StringUtil.containsIgnoreCase(accepts, "application/json") ? "application/json" : StringUtil.join(accepts, ",");
      }
   }

   public String selectHeaderContentType(String[] contentTypes) {
      if (contentTypes.length == 0) {
         return "application/json";
      } else {
         return StringUtil.containsIgnoreCase(contentTypes, "application/json") ? "application/json" : contentTypes[0];
      }
   }

   public String escapeString(String str) {
      try {
         return URLEncoder.encode(str, "utf8").replaceAll("\\+", "%20");
      } catch (UnsupportedEncodingException var3) {
         return str;
      }
   }

   public String serialize(Object obj, String contentType) throws ApiException {
      if (contentType.startsWith("application/json")) {
         return this.json.serialize(obj);
      } else {
         throw new ApiException(400, "can not serialize object into Content-Type: " + contentType);
      }
   }

   private <T> T deserialize(Response response, TypeRef returnType) throws ApiException {
      String contentType = null;
      List contentTypes = (List)response.getHeaders().get("Content-Type");
      if (contentTypes != null && !contentTypes.isEmpty()) {
         contentType = (String)contentTypes.get(0);
      }

      if (contentType == null) {
         throw new ApiException(500, "missing Content-Type in response");
      } else if (contentType.startsWith("application/json")) {
         String body;
         if (response.hasEntity()) {
            body = (String)response.readEntity(String.class);
         } else {
            body = "";
         }

         return body.length() > 0 ? this.json.deserialize(body, returnType) : null;
      } else if (contentType.startsWith("image")) {
         return (T)response.readEntity(InputStream.class);
      } else {
         throw new ApiException(500, "can not deserialize Content-Type: " + contentType);
      }
   }

   private Response getAPIResponse(String path, String method, List queryParams, Object body, byte[] binaryBody, Map headerParams, Map formParams, String accept, String contentType, String[] authNames) throws ApiException {
      String userAuthToken = null;

      Response var27;
      try {
         if (body != null && binaryBody != null) {
            throw new ApiException(500, "either body or binaryBody must be null");
         }

         Client client = this.getClient();
         Response response = null;
         StringBuilder b = new StringBuilder();
         b.append("?");
         if (queryParams != null) {
            Iterator var15 = queryParams.iterator();

            while(var15.hasNext()) {
               Pair queryParam = (Pair)var15.next();
               if (!queryParam.getName().isEmpty()) {
                  b.append(this.escapeString(queryParam.getName()));
                  b.append("=");
                  b.append(this.escapeString(queryParam.getValue()));
                  b.append("&");
               }
            }
         }

         String querystring = b.substring(0, b.length() - 1);
         WebTarget target = client.target(this.basePath + path + querystring);
         if (this.debugging) {
            Logger logger = Logger.getLogger(this.getClass().getName());
            Feature loggingFeature = new LoggingFeature(logger, Level.INFO, (LoggingFeature.Verbosity)null, null);
            target.register(loggingFeature);
         }

         if (this.authentication != null) {
            userAuthToken = this.authentication.login();
            this.authentication.setFilter(target);
         }

         Invocation.Builder builder;
         if (accept != null) {
            builder = target.request(accept);
         } else {
            builder = target.request();
         }

         Map.Entry entry;
         Iterator var26;
         for(var26 = headerParams.entrySet().iterator(); var26.hasNext(); builder = builder.header((String)entry.getKey(), entry.getValue())) {
            entry = (Map.Entry)var26.next();
         }

         var26 = this.defaultHeaderMap.entrySet().iterator();

         while(var26.hasNext()) {
            entry = (Map.Entry)var26.next();
            if (!headerParams.containsKey(entry.getKey())) {
               builder = builder.header((String)entry.getKey(), entry.getValue());
            }
         }

         if (this.authentication != null) {
            for(var26 = this.authentication.getAuthHeaders().entrySet().iterator(); var26.hasNext(); builder = builder.header((String)entry.getKey(), entry.getValue())) {
               entry = (Map.Entry)var26.next();
            }

            this.authentication.setHeader(builder, userAuthToken);
         }

         if ("GET".equals(method)) {
            response = builder.get();
         } else if ("POST".equals(method)) {
            response = builder.post(Entity.entity(body, contentType));
         } else if ("PUT".equals(method)) {
            response = builder.put(Entity.entity(body, contentType));
         } else {
            if (!"DELETE".equals(method)) {
               throw new ApiException(500, "unknown method type " + method);
            }

            response = builder.delete();
         }

         var27 = response;
      } finally {
         if (this.authentication != null && userAuthToken != null) {
            this.authentication.logout(userAuthToken);
         }

      }

      return var27;
   }

   public <T> T invokeAPI(String path, String method, List queryParams, Object body, byte[] binaryBody, Map headerParams, Map formParams, String accept, String contentType, String[] authNames, TypeRef returnType) throws ApiException {
      Response response = this.getAPIResponse(path, method, queryParams, body, binaryBody, headerParams, formParams, accept, contentType, authNames);
      this.statusCode = response.getStatusInfo().getStatusCode();
      this.responseHeaders = response.getHeaders();
      if (this.statusCode == 401) {
         throw new ApiException(response.getStatusInfo().getStatusCode(), "HTTP Error 401 - Unauthorized: Access is denied due to invalid credentials.", response.getHeaders(), null);
      } else if (response.getStatusInfo() == Response.Status.NO_CONTENT) {
         return null;
      } else if (response.getStatusInfo().getFamily() == Response.Status.Family.SUCCESSFUL) {
         return returnType == null ? null : this.deserialize(response, returnType);
      } else {
         String message = "error";
         String respBody = null;
         if (response.hasEntity()) {
            try {
               respBody = response.readEntity(String.class);
               message = respBody;
            } catch (RuntimeException var16) {
            }
         }

         throw new ApiException(response.getStatusInfo().getStatusCode(), message, response.getHeaders(), respBody);
      }
   }

   private String getXWWWFormUrlencodedParams(Map formParams) {
      StringBuilder formParamBuilder = new StringBuilder();
      Iterator var3 = formParams.entrySet().iterator();

      while(var3.hasNext()) {
         Map.Entry param = (Map.Entry)var3.next();
         String keyStr = (String)param.getKey();
         String valueStr = this.parameterToString(param.getValue());

         try {
            formParamBuilder.append(URLEncoder.encode(keyStr, "utf8")).append("=").append(URLEncoder.encode(valueStr, "utf8"));
            formParamBuilder.append("&");
         } catch (UnsupportedEncodingException var8) {
         }
      }

      String encodedFormParams = formParamBuilder.toString();
      if (encodedFormParams.endsWith("&")) {
         encodedFormParams = encodedFormParams.substring(0, encodedFormParams.length() - 1);
      }

      return encodedFormParams;
   }

   public void setSslContext(SSLContext sslContext) {
      this.sslContext = sslContext;
   }

   private Client getClient() {
      if (!this.hostMap.containsKey(this.basePath)) {
         ClientConfig config = new ClientConfig();
         config.property("jersey.config.client.suppressHttpComplianceValidation", true);
         Client client;
         if (this.sslContext != null) {
            client = ClientBuilder.newBuilder().sslContext(this.sslContext).withConfig(config).build();
         } else {
            client = ClientBuilder.newClient(config);
         }

         client.register(new CsrfProtectionFilter("CSRF"));
         this.hostMap.put(this.basePath, client);
      }

      return (Client)this.hostMap.get(this.basePath);
   }

   public JSON getJson() {
      return this.json;
   }
}
