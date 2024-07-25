package com.streamsets.datacollector.vault.api;

import com.google.api.client.http.GenericUrl;
import com.google.api.client.http.HttpContent;
import com.google.api.client.http.HttpHeaders;
import com.google.api.client.http.HttpRequest;
import com.google.api.client.http.HttpRequestFactory;
import com.google.api.client.http.HttpRequestInitializer;
import com.google.api.client.http.HttpResponse;
import com.google.api.client.http.HttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.JsonObjectParser;
import com.google.api.client.json.jackson2.JacksonFactory;
import com.streamsets.datacollector.vault.Secret;
import com.streamsets.datacollector.vault.VaultConfiguration;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class VaultEndpoint {
   private static final Logger LOG = LoggerFactory.getLogger(VaultEndpoint.class);
   private static final JsonFactory JSON_FACTORY = new JacksonFactory();
   private final HttpRequestFactory requestFactory;
   private final VaultConfiguration conf;

   public VaultEndpoint(final VaultConfiguration conf, HttpTransport transport) throws VaultException {
      this.conf = conf;
      this.requestFactory = transport.createRequestFactory(new HttpRequestInitializer() {
         public void initialize(HttpRequest request) throws IOException {
            request.setParser(new JsonObjectParser(VaultEndpoint.JSON_FACTORY));
            request.setHeaders((new HttpHeaders()).set("X-Vault-Token", conf.getToken()));
            request.setReadTimeout(conf.getReadTimeout());
            request.setConnectTimeout(conf.getOpenTimeout());
         }
      });
   }

   protected HttpRequestFactory getRequestFactory() {
      return this.requestFactory;
   }

   protected static JsonFactory getJsonFactory() {
      return JSON_FACTORY;
   }

   protected VaultConfiguration getConf() {
      return this.conf;
   }

   protected Secret getSecret(String path, String method, HttpContent content) throws VaultException {
      try {
         HttpRequest request = this.getRequestFactory().buildRequest(method, new GenericUrl(this.getConf().getAddress() + path), content);
         HttpResponse response = request.execute();
         if (!response.isSuccessStatusCode()) {
            LOG.error("Request failed status: {} message: {}", response.getStatusCode(), response.getStatusMessage());
         }

         return (Secret)response.parseAs(Secret.class);
      } catch (IOException var6) {
         LOG.error(var6.toString(), var6);
         throw new VaultException("Failed to authenticate: " + var6.toString(), var6);
      }
   }

   protected Secret getSecret(String path, String method) throws VaultException {
      return this.getSecret(path, method, null);
   }
}
