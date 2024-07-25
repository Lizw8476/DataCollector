package com.streamsets.pipeline.lib.http;

import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableList;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.lib.tls.TlsConfigBean;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import javax.net.ssl.SSLContext;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.core.Feature;
import org.apache.commons.lang3.StringUtils;
import org.glassfish.jersey.client.RequestEntityProcessing;
import org.glassfish.jersey.client.authentication.HttpAuthenticationFeature;
import org.glassfish.jersey.client.oauth1.AccessToken;
import org.glassfish.jersey.client.oauth1.ConsumerCredentials;
import org.glassfish.jersey.client.oauth1.OAuth1ClientSupport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class JerseyClientUtil {
   private static final Logger LOG = LoggerFactory.getLogger(JerseyClientUtil.class);

   private JerseyClientUtil() {
   }

   public static void configurePasswordAuth(AuthenticationType authType, String username, String password, ClientBuilder clientBuilder) {
      if (authType == AuthenticationType.BASIC) {
         clientBuilder.register(HttpAuthenticationFeature.basic(username, password));
      }

      if (authType == AuthenticationType.DIGEST) {
         clientBuilder.register(HttpAuthenticationFeature.digest(username, password));
      }

      if (authType == AuthenticationType.UNIVERSAL) {
         clientBuilder.register(HttpAuthenticationFeature.universal(username, password));
      }

   }

   public static AccessToken configureOAuth1(String consumerKey, String consumerSecret, String token, String tokenSecret, ClientBuilder clientBuilder) {
      ConsumerCredentials consumerCredentials = new ConsumerCredentials(consumerKey, consumerSecret);
      AccessToken accessToken = new AccessToken(token, tokenSecret);
      Feature feature = OAuth1ClientSupport.builder(consumerCredentials).feature().accessToken(accessToken).build();
      clientBuilder.register(feature);
      return accessToken;
   }

   public static ClientBuilder configureSslContext(TlsConfigBean conf, ClientBuilder clientBuilder) {
      SSLContext sslContext = conf.getSslContext();
      return sslContext == null ? clientBuilder : clientBuilder.sslContext(sslContext);
   }

   public static ClientBuilder configureProxy(String uri, String username, String password, ClientBuilder clientBuilder) {
      if (!StringUtils.isEmpty(uri)) {
         clientBuilder.property("jersey.config.client.proxy.uri", uri);
         LOG.debug("Using Proxy: '{}'", uri);
         if (!StringUtils.isEmpty(username)) {
            clientBuilder.property("jersey.config.client.proxy.username", username);
            LOG.debug("Using Proxy Username: '{}'", username);
         }

         if (!StringUtils.isEmpty(password)) {
            clientBuilder.property("jersey.config.client.proxy.password", password);
         }

         return clientBuilder;
      } else {
         return clientBuilder;
      }
   }

   public static void upgradeToJerseyConfigBean(List configs) {
      List configsToAdd = new ArrayList();
      List configsToRemove = new ArrayList();
      List movedConfigs = ImmutableList.of("conf.requestTimeoutMillis", "conf.numThreads", "conf.authType", "conf.oauth", "conf.basicAuth", "conf.useProxy", "conf.proxy", "conf.sslConfig");
      Iterator var4 = configs.iterator();

      while(var4.hasNext()) {
         Config config = (Config)var4.next();
         if (hasPrefixIn(movedConfigs, config.getName())) {
            configsToRemove.add(config);
            configsToAdd.add(new Config(config.getName().replace("conf.", "conf.client."), config.getValue()));
         }
      }

      configsToAdd.add(new Config("conf.client.transferEncoding", RequestEntityProcessing.CHUNKED));
      configs.removeAll(configsToRemove);
      configs.addAll(configsToAdd);
   }

   private static boolean hasPrefixIn(List movedConfigs, String name) {
      Preconditions.checkNotNull(name, "Config name cannot be null.");
      Iterator var2 = movedConfigs.iterator();

      String config;
      do {
         if (!var2.hasNext()) {
            return false;
         }

         config = (String)var2.next();
      } while(!name.startsWith(config));

      return true;
   }
}
