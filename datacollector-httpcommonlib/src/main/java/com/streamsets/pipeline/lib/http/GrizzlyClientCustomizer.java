package com.streamsets.pipeline.lib.http;

import com.ning.http.client.AsyncHttpClientConfig;
import com.ning.http.client.Realm;
import com.ning.http.client.Realm.AuthScheme;
import javax.ws.rs.client.Client;
import javax.ws.rs.core.Configuration;
import org.apache.commons.lang3.StringUtils;
import org.glassfish.jersey.grizzly.connector.GrizzlyConnectorProvider;

public class GrizzlyClientCustomizer implements GrizzlyConnectorProvider.AsyncClientCustomizer {
   private final boolean useProxy;
   private final String username;
   private final String password;

   public GrizzlyClientCustomizer(boolean useProxy, String username, String password) {
      this.useProxy = useProxy;
      this.username = username;
      this.password = password;
   }

   public AsyncHttpClientConfig.Builder customize(Client client, Configuration config, AsyncHttpClientConfig.Builder configBuilder) {
      if (this.useProxy && !StringUtils.isEmpty(this.username)) {
         Realm realm = (new Realm.RealmBuilder()).setScheme(AuthScheme.BASIC).setUsePreemptiveAuth(true).setTargetProxy(true).setPrincipal(this.username).setPassword(this.password).build();
         configBuilder.setRealm(realm);
      }

      return configBuilder;
   }
}
