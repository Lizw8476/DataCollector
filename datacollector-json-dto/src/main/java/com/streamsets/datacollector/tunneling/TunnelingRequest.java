package com.streamsets.datacollector.tunneling;

import java.util.HashMap;
import java.util.Map;

public class TunnelingRequest {
   private String id;
   private String path;
   private String queryString;
   private String method;
   private Map headers = new HashMap();
   private String mediaType = "application/json";
   private Object payload;

   public String getId() {
      return this.id;
   }

   public void setId(String id) {
      this.id = id;
   }

   public String getPath() {
      return this.path;
   }

   public void setPath(String path) {
      this.path = path;
   }

   public String getQueryString() {
      return this.queryString;
   }

   public void setQueryString(String queryString) {
      this.queryString = queryString;
   }

   public String getMethod() {
      return this.method;
   }

   public void setMethod(String method) {
      this.method = method;
   }

   public Map getHeaders() {
      return this.headers;
   }

   public void setHeaders(Map headers) {
      this.headers = headers;
   }

   public String getMediaType() {
      return this.mediaType;
   }

   public void setMediaType(String mediaType) {
      this.mediaType = mediaType;
   }

   public Object getPayload() {
      return this.payload;
   }

   public void setPayload(Object payload) {
      this.payload = payload;
   }
}
