package com.streamsets.pipeline.stage.web.service.adapter.interceptors;

import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientConnectionConfigurationBean;
import com.streamsets.pipeline.stage.webclient.common.security.WebClientOAuth1Credentials;
import java.util.Collections;
import java.util.List;
import se.akerfeldt.okhttp.signpost.OkHttpOAuthConsumer;
import se.akerfeldt.okhttp.signpost.SigningInterceptor;

public class OkHttpOAuth1InterceptorsCreator extends WebClientOAuth1Credentials implements OkHttpInterceptorsCreator {
   private final WebClientRealm realm;

   public OkHttpOAuth1InterceptorsCreator(WebClientRealm realm) {
      super(realm);
      this.realm = realm;
   }

   public List create() {
      WebClientConnectionConfigurationBean connection = this.realm.getConfiguration().connection();
      OkHttpOAuthConsumer consumer = new OkHttpOAuthConsumer(this.getConsumerKey(), this.getConsumerSecret());
      consumer.setTokenWithSecret(this.getAccessToken(), this.getAccessSecret());
      return Collections.singletonList(new SigningInterceptor(consumer));
   }
}
