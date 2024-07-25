package com.streamsets.datacollector.util;

import java.util.Properties;

public class EmrState {
   private static final String STATE = "state";
   private static final String MESSAGE = "message";
   private static final String APP_ID = "appId";
   private Properties properties = new Properties();

   public void setState(String statusString) {
      if (statusString != null) {
         this.properties.put("state", statusString);
      }

   }

   public void setMessage(String message) {
      if (message != null) {
         this.properties.put("message", message);
      }

   }

   public Properties toProperties() {
      return this.properties;
   }

   public void setAppId(String appId) {
      if (appId != null) {
         this.properties.put("appId", appId);
      }

   }
}
