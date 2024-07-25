package com.streamsets.pipeline.stage.web.service.adapter.authenticator;

import com.burgstaller.okhttp.digest.CachingAuthenticator;
import java.util.Map;
import java.util.Optional;
import okhttp3.Authenticator;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.Route;

public abstract class BaseAuthenticator implements Authenticator, CachingAuthenticator {
   private Optional header = Optional.empty();

   public Request authenticate(Route route, Response response) {
      return this.authenticateWithState(route, response.request());
   }

   public Request authenticateWithState(Route route, Request request) {
      this.header = this.header.or(() -> {
         return Optional.of(this.buildHeader());
      });
      return request.newBuilder().header((String)((Map.Entry)this.header.get()).getKey(), (String)((Map.Entry)this.header.get()).getValue()).build();
   }

   public abstract Map.Entry buildHeader();
}
