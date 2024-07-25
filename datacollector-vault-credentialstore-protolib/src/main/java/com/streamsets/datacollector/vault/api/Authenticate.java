package com.streamsets.datacollector.vault.api;

import com.google.api.client.http.HttpContent;
import com.google.api.client.http.HttpTransport;
import com.google.api.client.http.json.JsonHttpContent;
import com.google.common.collect.ImmutableMap;
import com.streamsets.datacollector.vault.Secret;
import com.streamsets.datacollector.vault.VaultConfiguration;
import java.util.Collections;

public class Authenticate extends VaultEndpoint {
   public Authenticate(VaultConfiguration conf, HttpTransport transport) throws VaultException {
      super(conf, transport);
   }

   public Secret appId(String appId, String userId) throws VaultException {
      HttpContent content = new JsonHttpContent(getJsonFactory(), ImmutableMap.of("app_id", appId, "user_id", userId));
      return this.getSecret("/v1/auth/app-id/login", "POST", content);
   }

   public Secret appRole(String roleId, String secretId, String namespace) throws VaultException {
      HttpContent content = new JsonHttpContent(getJsonFactory(), ImmutableMap.of("role_id", roleId, "secret_id", secretId));
      namespace = namespace.replaceAll("\\s+", "");
      if (!namespace.endsWith("/")) {
         namespace = namespace.concat("/");
      }

      return this.getSecret("/v1/" + namespace + "auth/approle/login", "POST", content);
   }

   public Secret renewSelf() throws VaultException {
      HttpContent content = new JsonHttpContent(getJsonFactory(), Collections.emptyMap());
      return this.getSecret("/v1/auth/token/renew-self", "POST", content);
   }
}
