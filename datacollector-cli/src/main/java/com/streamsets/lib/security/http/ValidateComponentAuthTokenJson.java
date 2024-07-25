package com.streamsets.lib.security.http;

public class ValidateComponentAuthTokenJson {
   private String authToken;
   private String componentId;

   public String getAuthToken() {
      return this.authToken;
   }

   public void setAuthToken(String authToken) {
      this.authToken = authToken;
   }

   public String getComponentId() {
      return this.componentId;
   }

   public void setComponentId(String componentId) {
      this.componentId = componentId;
   }
}
