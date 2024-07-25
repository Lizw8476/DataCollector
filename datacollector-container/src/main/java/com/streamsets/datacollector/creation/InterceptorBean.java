package com.streamsets.datacollector.creation;

import com.streamsets.datacollector.config.InterceptorDefinition;
import com.streamsets.datacollector.stagelibrary.ClassLoaderReleaser;
import com.streamsets.pipeline.api.interceptor.Interceptor;

public class InterceptorBean {
   private final InterceptorDefinition definition;
   private final Interceptor interceptor;
   private final ClassLoaderReleaser classLoaderReleaser;

   public InterceptorBean(InterceptorDefinition definition, Interceptor interceptor, ClassLoaderReleaser classLoaderReleaser) {
      this.definition = definition;
      this.interceptor = interceptor;
      this.classLoaderReleaser = classLoaderReleaser;
   }

   public InterceptorDefinition getDefinition() {
      return this.definition;
   }

   public Interceptor getInterceptor() {
      return this.interceptor;
   }

   public void releaseClassLoader() {
      this.classLoaderReleaser.releaseStageClassLoader(this.interceptor.getClass().getClassLoader());
   }

   public String getMetricName() {
      return this.getDefinition().getKlass().getName().replace(".", "_");
   }
}
