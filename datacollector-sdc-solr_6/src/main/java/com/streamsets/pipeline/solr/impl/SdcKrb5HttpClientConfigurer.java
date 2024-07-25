package com.streamsets.pipeline.solr.impl;

import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.security.Principal;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import javax.security.auth.login.AppConfigurationEntry;
import javax.security.auth.login.Configuration;
import org.apache.http.HttpEntity;
import org.apache.http.HttpEntityEnclosingRequest;
import org.apache.http.HttpException;
import org.apache.http.HttpRequest;
import org.apache.http.HttpRequestInterceptor;
import org.apache.http.auth.AuthSchemeRegistry;
import org.apache.http.auth.AuthScope;
import org.apache.http.auth.Credentials;
import org.apache.http.entity.BufferedHttpEntity;
import org.apache.http.impl.auth.SPNegoSchemeFactory;
import org.apache.http.impl.client.DefaultHttpClient;
import org.apache.http.protocol.HttpContext;
import org.apache.solr.client.solrj.impl.HttpClientConfigurer;
import org.apache.solr.client.solrj.impl.SolrPortAwareCookieSpecFactory;
import org.apache.solr.common.params.SolrParams;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SdcKrb5HttpClientConfigurer extends HttpClientConfigurer {
   private static final Logger logger = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());
   private HttpRequestInterceptor bufferedEntityInterceptor = new HttpRequestInterceptor() {
      public void process(HttpRequest request, HttpContext context) throws HttpException, IOException {
         if (request instanceof HttpEntityEnclosingRequest) {
            HttpEntityEnclosingRequest enclosingRequest = (HttpEntityEnclosingRequest)request;
            HttpEntity requestEntity = enclosingRequest.getEntity();
            enclosingRequest.setEntity(new BufferedHttpEntity(requestEntity));
         }

      }
   };

   public void configure(DefaultHttpClient httpClient, SolrParams config) {
      super.configure(httpClient, config);
      String useSubjectCredsProp = "javax.security.auth.useSubjectCredsOnly";
      String useSubjectCredsVal = System.getProperty("javax.security.auth.useSubjectCredsOnly");
      if (useSubjectCredsVal == null) {
         System.setProperty("javax.security.auth.useSubjectCredsOnly", "false");
      } else if (!useSubjectCredsVal.toLowerCase(Locale.ROOT).equals("false")) {
         logger.warn("System Property: javax.security.auth.useSubjectCredsOnly set to: " + useSubjectCredsVal + " not false.  SPNego authentication may not be successful.");
      }

      AuthSchemeRegistry registry = new AuthSchemeRegistry();
      registry.register("Negotiate", new SPNegoSchemeFactory(true, false));
      httpClient.setAuthSchemes(registry);
      Credentials useJaasCreds = new Credentials() {
         public String getPassword() {
            return null;
         }

         public Principal getUserPrincipal() {
            return null;
         }
      };
      SolrPortAwareCookieSpecFactory cookieFactory = new SolrPortAwareCookieSpecFactory();
      httpClient.getCookieSpecs().register("solr-portaware", cookieFactory);
      httpClient.getParams().setParameter("http.protocol.cookie-policy", "solr-portaware");
      httpClient.getCredentialsProvider().setCredentials(AuthScope.ANY, useJaasCreds);
      httpClient.addRequestInterceptor(this.bufferedEntityInterceptor);
   }

   private static class SolrJaasConfiguration extends Configuration {
      private Configuration baseConfig;
      private Set initiateAppNames = new HashSet(Arrays.asList("com.sun.security.jgss.krb5.initiate", "com.sun.security.jgss.initiate"));

      public SolrJaasConfiguration() {
         try {
            this.baseConfig = Configuration.getConfiguration();
         } catch (SecurityException var2) {
            this.baseConfig = null;
         }

      }

      public AppConfigurationEntry[] getAppConfigurationEntry(String appName) {
         return Configuration.getConfiguration().getAppConfigurationEntry(appName);
      }
   }
}
