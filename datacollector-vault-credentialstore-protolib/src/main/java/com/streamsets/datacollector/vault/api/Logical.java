package com.streamsets.datacollector.vault.api;

import com.google.api.client.http.HttpContent;
import com.google.api.client.http.HttpTransport;
import com.google.api.client.http.json.JsonHttpContent;
import com.streamsets.datacollector.vault.Secret;
import com.streamsets.datacollector.vault.VaultConfiguration;
import java.util.Map;

public class Logical extends VaultEndpoint {
   public Logical(VaultConfiguration conf, HttpTransport transport) throws VaultException {
      super(conf, transport);
   }

   public Secret read(String path) throws VaultException {
      return this.getSecret("/v1/" + path, "GET");
   }

   public Secret write(String path, Map params) throws VaultException {
      HttpContent content = new JsonHttpContent(getJsonFactory(), params);
      return this.getSecret("/v1/" + path, "POST", content);
   }
}
