package com.streamsets.datacollector.tunneling;

import java.util.HashMap;
import java.util.Map;

public class TunnelingResponse {
   private String id;
   private int status;
   private Object payload;
   private Map headers = new HashMap();

   public String getId() {
      return this.id;
   }

   public void setId(String id) {
      this.id = id;
   }

   public int getStatus() {
      return this.status;
   }

   public void setStatus(int status) {
      this.status = status;
   }

   public Object getPayload() {
      return this.payload;
   }

   public void setPayload(Object payload) {
      this.payload = payload;
   }

   public Map getHeaders() {
      return this.headers;
   }

   public void setHeaders(Map headers) {
      this.headers = headers;
   }
}
