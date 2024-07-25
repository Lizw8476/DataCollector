package com.streamsets.lib.security;

import java.util.HashMap;
import java.util.Map;

public class RegistrationResponseJson {
   private Map<String, String> configuration = new HashMap();
   private Map<String, Object> dpmAttributes = new HashMap();

   public Map<String, String> getConfiguration() {
      return this.configuration;
   }

   public void setConfiguration(Map configuration) {
      this.configuration = configuration;
   }

   public Map<String, Object> getDpmAttributes() {
      return this.dpmAttributes;
   }

   public RegistrationResponseJson setDpmAttributes(Map dpmAttributes) {
      this.dpmAttributes = dpmAttributes;
      return this;
   }
}
