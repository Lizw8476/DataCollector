package com.streamsets.pipeline.stage.webclient.common.condition.resilience.context;

import com.streamsets.pipeline.stage.webclient.common.context.WebClientRealm;
import okhttp3.Request;
import okhttp3.Response;

public class OkHttpTaskRetryContext extends TaskRetryContext {
   private Request request;
   private Response response;

   public OkHttpTaskRetryContext(WebClientRealm realm) {
      super(realm);
   }

   public Request getRequest() {
      return this.request;
   }

   public OkHttpTaskRetryContext setRequest(Request request) {
      this.request = request;
      return this;
   }

   public Response getResponse() {
      return this.response;
   }

   public OkHttpTaskRetryContext setResponse(Response response) {
      this.response = response;
      return this;
   }

   public void reset() {
      super.reset();
      this.request = null;
      this.response = null;
   }
}
