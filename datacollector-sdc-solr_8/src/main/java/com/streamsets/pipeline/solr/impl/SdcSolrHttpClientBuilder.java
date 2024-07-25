package com.streamsets.pipeline.solr.impl;

import java.lang.invoke.MethodHandles;
import java.security.Principal;
import java.util.Locale;
import org.apache.http.auth.AuthScope;
import org.apache.http.auth.Credentials;
import org.apache.http.client.CredentialsProvider;
import org.apache.http.config.RegistryBuilder;
import org.apache.http.impl.auth.SPNegoSchemeFactory;
import org.apache.http.impl.client.BasicCredentialsProvider;
import org.apache.solr.client.solrj.impl.SolrHttpClientBuilder;
import org.apache.solr.client.solrj.impl.SolrPortAwareCookieSpecFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SdcSolrHttpClientBuilder {
   private static final Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());
   private static final String FALSE = "false";
   private static final String USE_SUBJECT_CREDENTIALS_PROPERTY = "javax.security.auth.useSubjectCredsOnly";

   static SolrHttpClientBuilder create() {
      SolrHttpClientBuilder solrHttpClientBuilder = SolrHttpClientBuilder.create();
      String useSubjectCredentialsProperty = "javax.security.auth.useSubjectCredsOnly";
      String useSubjectCredentialsValue = System.getProperty("javax.security.auth.useSubjectCredsOnly");
      if (useSubjectCredentialsValue == null) {
         System.setProperty("javax.security.auth.useSubjectCredsOnly", "false");
      } else if (!useSubjectCredentialsValue.toLowerCase(Locale.ROOT).equals("false")) {
         LOG.warn(String.format("System Property: %s set to: %s not false. SPNego authentication may not be successful.", "javax.security.auth.useSubjectCredsOnly", useSubjectCredentialsValue));
      }

      solrHttpClientBuilder.setAuthSchemeRegistryProvider(() -> {
         return RegistryBuilder.create().register("Negotiate", new SPNegoSchemeFactory(true)).build();
      });
      SolrPortAwareCookieSpecFactory cookieFactory = new SolrPortAwareCookieSpecFactory();
      solrHttpClientBuilder.setCookieSpecRegistryProvider(() -> {
         return RegistryBuilder.create().register("solr-portaware", cookieFactory).build();
      });
      Credentials jassCredentials = new Credentials() {
         public String getPassword() {
            return null;
         }

         public Principal getUserPrincipal() {
            return null;
         }
      };
      CredentialsProvider credentialsProvider = new BasicCredentialsProvider();
      credentialsProvider.setCredentials(AuthScope.ANY, jassCredentials);
      solrHttpClientBuilder.setDefaultCredentialsProvider(() -> {
         return credentialsProvider;
      });
      return solrHttpClientBuilder;
   }
}
