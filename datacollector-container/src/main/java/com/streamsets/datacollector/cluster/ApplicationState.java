package com.streamsets.datacollector.cluster;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.base.Optional;
import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Properties;

public class ApplicationState {
   private static final String APP_ID = "id";
   private static final String dirID = "dirId";
   private static final String SDC_TOKEN = "sdcToken";
   private static final String EMR_CONFIG = "emrConfig";
   private final Map backingMap;

   public ApplicationState() {
      this.backingMap = new HashMap();
   }

   public ApplicationState(Map map) {
      this();
      if (map != null) {
         Iterator var2 = map.entrySet().iterator();

         while(var2.hasNext()) {
            Map.Entry entry = (Map.Entry)var2.next();
            if (entry.getValue() != null) {
               if (((String)entry.getKey()).equals("emrConfig")) {
                  Properties properties = (Properties)(new ObjectMapper()).convertValue(entry.getValue(), Properties.class);
                  this.backingMap.put((String)entry.getKey(), properties);
               } else {
                  this.backingMap.put((String)entry.getKey(), entry.getValue());
               }
            }
         }
      }

   }

   public String getSdcToken() {
      return (String)this.backingMap.get("sdcToken");
   }

   public void setSdcToken(String sdcToken) {
      if (sdcToken != null) {
         this.backingMap.put("sdcToken", sdcToken);
      }

   }

   public void setDirId(String dirId) {
      if (dirId != null) {
         this.backingMap.put("dirId", dirId);
      }

   }

   public Properties getEmrConfig() {
      return (Properties)this.backingMap.get("emrConfig");
   }

   public void setEmrConfig(Properties properties) {
      this.backingMap.put("emrConfig", properties);
   }

   public Optional getDirId() {
      return Optional.fromNullable((String)this.backingMap.get("dirId"));
   }

   public String getAppId() {
      return (String)this.backingMap.get("id");
   }

   public void setAppId(String appId) {
      if (appId != null) {
         this.backingMap.put("id", appId);
      }

   }

   public Map getMap() {
      return ImmutableMap.copyOf(this.backingMap);
   }

   public String toString() {
      return Utils.format("ApplicationState = {}", new Object[]{this.backingMap});
   }
}
