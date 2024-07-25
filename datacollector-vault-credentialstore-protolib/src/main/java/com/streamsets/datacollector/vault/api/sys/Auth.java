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

public class Auth extends VaultEndpoint {
   private static final Logger LOG = LoggerFactory.getLogger(Auth.class);

   public Auth(VaultConfiguration conf, HttpTransport transport) throws VaultException {
      super(conf, transport);
   }

   public boolean enable(String path, String type, String description) throws VaultException {
      Map data = new HashMap();
      data.put("type", type);
      if (description != null) {
         data.put("description", description);
      }

      HttpContent content = new JsonHttpContent(getJsonFactory(), data);

      try {
         HttpRequest request = this.getRequestFactory().buildRequest("POST", new GenericUrl(this.getConf().getAddress() + "/v1/sys/auth/" + path), content);
         HttpResponse response = request.execute();
         if (!response.isSuccessStatusCode()) {
            LOG.error("Request failed status: {} message: {}", response.getStatusCode(), response.getStatusMessage());
         }

         return response.isSuccessStatusCode();
      } catch (IOException var8) {
         LOG.error(var8.toString(), var8);
         throw new VaultException("Failed to authenticate: " + var8.toString(), var8);
      }
   }

   public boolean enable(String path, String type) throws VaultException {
      return this.enable(path, type, null);
   }
}
