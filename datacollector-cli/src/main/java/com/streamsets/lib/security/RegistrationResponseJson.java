package com.streamsets.lib.security;

import java.util.HashMap;
import java.util.Map;

public class RegistrationResponseJson {
   private Map configuration = new HashMap();
   private Map dpmAttributes = new HashMap();

   public Map getConfiguration() {
      return this.configuration;
   }

   public void setConfiguration(Map configuration) {
      this.configuration = configuration;
   }

   public Map getDpmAttributes() {
      return this.dpmAttributes;
   }

   public RegistrationResponseJson setDpmAttributes(Map dpmAttributes) {
      this.dpmAttributes = dpmAttributes;
      return this;
   }
}
