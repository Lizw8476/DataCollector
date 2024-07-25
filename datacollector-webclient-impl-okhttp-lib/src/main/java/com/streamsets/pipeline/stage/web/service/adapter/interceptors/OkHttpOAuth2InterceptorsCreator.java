package com.streamsets.pipeline.stage.web.service.adapter.interceptors;

import com.streamsets.pipeline.stage.webclient.common.condition.security.service.OkHttpOAuth2Service;
import com.streamsets.pipeline.stage.webclient.common.condition.security.service.OkHttpOAuth2ServiceImpl;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.security.WebClientOAuth2Credentials;
import java.util.Collections;
import java.util.List;

public class OkHttpOAuth2InterceptorsCreator extends WebClientOAuth2Credentials implements OkHttpInterceptorsCreator {
   private final WebClientRealm realm;

   public OkHttpOAuth2InterceptorsCreator(WebClientRealm realm) {
      super(realm);
      this.realm = realm;
   }

   public List create() {
      OkHttpOAuth2Service okHttpOAuth2Service = new OkHttpOAuth2ServiceImpl(this.asWebClientOAuth2Credentials());
      OkHttpOAuth2Interceptor okHttpOAuth2Interceptor = new OkHttpOAuth2Interceptor(okHttpOAuth2Service.getAccessToken());
      return Collections.singletonList(okHttpOAuth2Interceptor);
   }
}
