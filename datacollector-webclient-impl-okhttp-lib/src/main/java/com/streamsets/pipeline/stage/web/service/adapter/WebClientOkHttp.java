package com.streamsets.pipeline.stage.web.service.adapter;

import com.burgstaller.okhttp.AuthenticationCacheInterceptor;
import com.burgstaller.okhttp.CachingAuthenticatorDecorator;
import com.streamsets.pipeline.stage.web.service.adapter.authenticator.OkHttpAuthenticatorCreator;
import com.streamsets.pipeline.stage.web.service.adapter.authenticator.OkHttpAuthenticatorCreatorImpl;
import com.streamsets.pipeline.stage.web.service.adapter.authenticator.OkHttpProxyAuthenticatorCreator;
import com.streamsets.pipeline.stage.web.service.adapter.interceptors.OkHttpInterceptorsCreator;
import com.streamsets.pipeline.stage.web.service.adapter.interceptors.OkHttpInterceptorsCreatorImpl;
import com.streamsets.pipeline.stage.webclient.common.condition.error.OkHttpExceptionMatcher;
import com.streamsets.pipeline.stage.webclient.common.condition.error.OkHttpStatusMatcher;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientExceptionMatcher;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientStatusMatcher;
import com.streamsets.pipeline.stage.webclient.common.condition.resilience.agent.OkHttpTaskRetryAgent;
import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.contract.WebClientPlan;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.contract.WebClientTask;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.plan.WebClientPlanSpecification;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.entity.task.WebClientTaskSpecification;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.runner.plan.OkHttpBasePlan;
import com.streamsets.pipeline.stage.webclient.common.handler.gathering.runner.task.OkHttpBaseTask;
import com.streamsets.pipeline.stage.webclient.common.security.WebClientCredentials;
import com.streamsets.pipeline.stage.webclient.common.security.WebClientProxyCredentials;
import com.streamsets.pipeline.stage.webclient.service.adapter.WebClientAdapter;
import java.net.Proxy;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.X509TrustManager;
import nl.altindag.ssl.SSLFactory;
import okhttp3.OkHttpClient;

public class WebClientOkHttp implements WebClientAdapter {
   private WebClientRealm realm;
   private WebClientExceptionMatcher exceptionMatcher;
   private WebClientStatusMatcher statusMatcher;
   private OkHttpClient client = new OkHttpClient();

   public WebClientAdapter.Builder builder() {
      return new Builder(this);
   }

   private void setup(WebClientRealm realm) {
      this.realm = realm;
      this.exceptionMatcher = new OkHttpExceptionMatcher();
      this.statusMatcher = new OkHttpStatusMatcher();
   }

   private void addInterceptors(OkHttpClient.Builder builder) {
      OkHttpInterceptorsCreator interceptors = new OkHttpInterceptorsCreatorImpl(this.realm);
      List var10000 = interceptors.create();
      Objects.requireNonNull(builder);
      var10000.forEach(builder::addInterceptor);
   }

   public WebClientRealm realm() {
      return this.realm;
   }

   public WebClientExceptionMatcher exceptionMatcher() {
      return this.exceptionMatcher;
   }

   public WebClientStatusMatcher statusMatcher() {
      return this.statusMatcher;
   }

   public WebClientPlan plan(WebClientRealm realm, WebClientPlanSpecification specification) {
      return new OkHttpBasePlan(realm, this, specification);
   }

   public WebClientTask task(WebClientRealm realm, WebClientTaskSpecification specification) {
      return new OkHttpBaseTask(realm, this, specification);
   }

   public OkHttpTaskRetryAgent taskRetry(WebClientRealm realm) {
      return new OkHttpTaskRetryAgent(realm);
   }

   public void close() throws Exception {
      throw new UnsupportedOperationException();
   }

   public OkHttpClient getClient() {
      return this.client;
   }

   class Builder implements WebClientAdapter.Builder {
      private final OkHttpClient.Builder builder;
      private final WebClientOkHttp adapter;

      public Builder(WebClientOkHttp adapter) {
         this.adapter = adapter;
         this.builder = new OkHttpClient.Builder();
      }

      public WebClientAdapter.Builder withCredentials(WebClientCredentials credentials) {
         OkHttpAuthenticatorCreator authenticator = new OkHttpAuthenticatorCreatorImpl(credentials);
         Map authCache = new ConcurrentHashMap();
         this.builder.authenticator(new CachingAuthenticatorDecorator(authenticator.create(), authCache)).addInterceptor(new AuthenticationCacheInterceptor(authCache));
         return this;
      }

      public WebClientAdapter.Builder withSSL(SSLFactory sslFactory) {
         this.builder.sslSocketFactory(sslFactory.getSslSocketFactory(), (X509TrustManager)sslFactory.getTrustManager().orElseThrow());
         return this;
      }

      public WebClientAdapter.Builder withProxy(Proxy proxy, WebClientProxyCredentials proxyCredentials) {
         this.builder.proxy(proxy);
         this.builder.proxyAuthenticator((new OkHttpProxyAuthenticatorCreator(proxyCredentials)).create());
         return this;
      }

      public WebClientAdapter build(WebClientRealm realm) {
         WebClientOkHttp.this.setup(realm);
         WebClientOkHttp.this.addInterceptors(this.builder);
         this.adapter.client = this.builder.connectTimeout(WebClientOkHttp.this.realm().getRetryRepository().getConnectTimeout(), TimeUnit.MILLISECONDS).writeTimeout(WebClientOkHttp.this.realm().getRetryRepository().getRequestTimeout(), TimeUnit.MILLISECONDS).readTimeout(WebClientOkHttp.this.realm().getRetryRepository().getResponseTimeout(), TimeUnit.MILLISECONDS).callTimeout(realm.getRetryRepository().getInvokeTimeout(), TimeUnit.MILLISECONDS).build();
         return this.adapter;
      }
   }
}
