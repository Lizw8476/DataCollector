package com.streamsets.pipeline.api.interceptor;

import java.util.Collections;
import java.util.List;

public abstract class BaseInterceptor implements Interceptor {
   private Interceptor.Context context;

   protected Interceptor.Context getContext() {
      return this.context;
   }

   public List init(Interceptor.Context context) {
      this.context = context;
      return this.init();
   }

   protected List init() {
      return Collections.emptyList();
   }

   public void destroy() {
   }
}
