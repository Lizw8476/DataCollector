package com.streamsets.pipeline.stage.webclient.common.security;

import com.streamsets.pipeline.stage.webclient.common.description.WebClientConnectionConfigurationBean;
import nl.altindag.ssl.SSLFactory;

public class WebClientSSLContext {
   private WebClientConnectionConfigurationBean config;
   private SSLFactory.Builder builder;

   public WebClientConnectionConfigurationBean getConfig() {
      return this.config;
   }

   public SSLFactory.Builder getBuilder() {
      return this.builder;
   }

   public void setConfig(WebClientConnectionConfigurationBean config) {
      this.config = config;
   }

   public void setBuilder(SSLFactory.Builder builder) {
      this.builder = builder;
   }
}
