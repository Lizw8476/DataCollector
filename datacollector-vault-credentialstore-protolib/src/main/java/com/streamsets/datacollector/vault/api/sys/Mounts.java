package com.streamsets.datacollector.vault.api.sys;

import com.google.api.client.http.GenericUrl;
import com.google.api.client.http.HttpContent;
import com.google.api.client.http.HttpRequest;
import com.google.api.client.http.HttpResponse;
import com.google.api.client.http.HttpTransport;
import com.google.api.client.http.json.JsonHttpContent;
import com.streamsets.datacollector.vault.VaultConfiguration;
import com.streamsets.datacollector.vault.api.VaultEndpoint;
import com.streamsets.datacollector.vault.api.VaultException;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Mounts extends VaultEndpoint {
   private static final Logger LOG = LoggerFactory.getLogger(Mounts.class);

   public Mounts(VaultConfiguration conf, HttpTransport transport) throws VaultException {
      super(conf, transport);
   }

   public boolean mount(String path, String type, String description, Map config) throws VaultException {
      Map data = new HashMap();
      data.put("type", type);
      if (description != null) {
         data.put("description", description);
      }

      if (config != null) {
         data.put("config", config);
      }

      HttpContent content = new JsonHttpContent(getJsonFactory(), data);

      try {
         HttpRequest request = this.getRequestFactory().buildRequest("POST", new GenericUrl(this.getConf().getAddress() + "/v1/sys/mounts/" + path), content);
         HttpResponse response = request.execute();
         if (!response.isSuccessStatusCode()) {
            LOG.error("Request failed status: {} message: {}", response.getStatusCode(), response.getStatusMessage());
         }

         return response.isSuccessStatusCode();
      } catch (IOException var9) {
         LOG.error(var9.toString(), var9);
         throw new VaultException("Failed to authenticate: " + var9.toString(), var9);
      }
   }

   public boolean mount(String path, String type, String description) throws VaultException {
      return this.mount(path, type, description, null);
   }

   public boolean mount(String path, String type) throws VaultException {
      return this.mount(path, type, null, null);
   }
}
