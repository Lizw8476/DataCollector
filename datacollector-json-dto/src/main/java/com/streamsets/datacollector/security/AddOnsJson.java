package com.streamsets.datacollector.security;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class AddOnsJson {
   private List enabled;
   private List disabled;
   private Map instanceFeatureMap = new HashMap();

   public List getEnabled() {
      return this.enabled;
   }

   public void setEnabled(List enabled) {
      this.enabled = enabled;
   }

   public List getDisabled() {
      return this.disabled;
   }

   public void setDisabled(List disabled) {
      this.disabled = disabled;
   }

   public Map getInstanceFeatureMap() {
      return this.instanceFeatureMap;
   }

   public void setInstanceFeatureMap(Map instanceFeatureMap) {
      this.instanceFeatureMap = instanceFeatureMap;
   }
}
