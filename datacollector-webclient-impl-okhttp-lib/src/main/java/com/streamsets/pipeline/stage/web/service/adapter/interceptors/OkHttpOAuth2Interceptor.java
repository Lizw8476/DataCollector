package com.streamsets.pipeline.stage.web.service.adapter.interceptors;

import java.io.IOException;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

public class OkHttpOAuth2Interceptor implements Interceptor {
   private final String accessToken;
   private static final String HEADER_AUTHORIZATION_KEY = "Authorization";
   private static final String HEADER_AUTHORIZATION_VALUE_PREFIX = "Bearer ";

   public OkHttpOAuth2Interceptor(String accessToken) {
      this.accessToken = accessToken;
   }

   public Response intercept(Interceptor.Chain chain) throws IOException {
      Request request = chain.request().newBuilder().addHeader("Authorization", "Bearer " + this.accessToken).build();
      return chain.proceed(request);
   }
}
