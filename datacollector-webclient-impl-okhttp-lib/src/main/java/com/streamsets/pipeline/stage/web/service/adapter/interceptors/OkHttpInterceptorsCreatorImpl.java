package com.streamsets.pipeline.stage.web.service.adapter.interceptors;

import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.description.WebClientConnectionConfigurationBean;
import java.util.LinkedList;
import java.util.List;

public class OkHttpInterceptorsCreatorImpl implements OkHttpInterceptorsCreator {
   private final WebClientRealm realm;

   public OkHttpInterceptorsCreatorImpl(WebClientRealm realm) {
      this.realm = realm;
   }

   public List create() {
      List interceptors = new LinkedList();
      WebClientConnectionConfigurationBean connection = this.realm.getConfiguration().connection();
      OkHttpInterceptorsCreator creator = null;
      switch (connection.authenticationScheme) {
         case OAuth1:
            OkHttpInterceptorsCreator creator = new OkHttpOAuth1InterceptorsCreator(this.realm);
            interceptors.addAll(creator.create());
            break;
         case OAuth2:
            creator = new OkHttpOAuth2InterceptorsCreator(this.realm);
            interceptors.addAll(creator.create());
      }

      return interceptors;
   }
}
