package com.streamsets.datacollector.creation;

import com.streamsets.datacollector.config.ServiceConfiguration;
import com.streamsets.datacollector.config.ServiceDefinition;
import com.streamsets.datacollector.stagelibrary.ClassLoaderReleaser;
import com.streamsets.pipeline.api.service.Service;

public class ServiceBean {
   private final ServiceDefinition definition;
   private final ServiceConfiguration conf;
   private final Service service;
   private final ClassLoaderReleaser classLoaderReleaser;

   public ServiceBean(ServiceDefinition definition, ServiceConfiguration conf, Service service, ClassLoaderReleaser classLoaderReleaser) {
      this.definition = definition;
      this.conf = conf;
      this.service = service;
      this.classLoaderReleaser = classLoaderReleaser;
   }

   public ServiceDefinition getDefinition() {
      return this.definition;
   }

   public ServiceConfiguration getConf() {
      return this.conf;
   }

   public Service getService() {
      return this.service;
   }

   public void releaseClassLoader() {
      this.classLoaderReleaser.releaseStageClassLoader(this.service.getClass().getClassLoader());
   }
}
