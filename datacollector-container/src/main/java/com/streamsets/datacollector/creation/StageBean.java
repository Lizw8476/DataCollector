package com.streamsets.datacollector.creation;

import com.streamsets.datacollector.config.ServiceDefinition;
import com.streamsets.datacollector.config.StageConfiguration;
import com.streamsets.datacollector.config.StageDefinition;
import com.streamsets.datacollector.stagelibrary.ClassLoaderReleaser;
import com.streamsets.pipeline.api.ProtoSource;
import com.streamsets.pipeline.api.Stage;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;

public class StageBean {
   private final StageDefinition definition;
   private final StageConfiguration conf;
   private final StageConfigBean systemConfigs;
   private final Stage stage;
   private final ClassLoaderReleaser classLoaderReleaser;
   private final List<ServiceBean> services;
   private final List<InterceptorBean> preInterceptors;
   private final List<InterceptorBean> postInterceptors;

   public StageBean(StageDefinition definition, StageConfiguration conf, StageConfigBean systemConfigs, Stage stage, ClassLoaderReleaser classLoaderReleaser, List services, List preInterceptors, List postInterceptors) {
      this.definition = definition;
      this.conf = conf;
      this.systemConfigs = systemConfigs;
      this.stage = stage;
      this.classLoaderReleaser = classLoaderReleaser;
      this.services = Collections.unmodifiableList(services);
      this.preInterceptors = Collections.unmodifiableList(preInterceptors);
      this.postInterceptors = Collections.unmodifiableList(postInterceptors);
   }

   public StageDefinition getDefinition() {
      return this.definition;
   }

   public StageConfiguration getConfiguration() {
      return this.conf;
   }

   public StageConfigBean getSystemConfigs() {
      return this.systemConfigs;
   }

   public Stage getStage() {
      return this.stage;
   }

   public List<ServiceBean> getServices() {
      return this.services;
   }

   public List<InterceptorBean> getPreInterceptors() {
      return this.preInterceptors;
   }

   public List<InterceptorBean> getPostInterceptors() {
      return this.postInterceptors;
   }

   public ServiceBean getService(Class service) {
      for(ServiceBean serviceBean : services) {
         if(serviceBean.getDefinition().getProvides() == service) {
            return serviceBean;
         }
      }
      return null;
   }

   public void releaseClassLoader() {
      this.classLoaderReleaser.releaseStageClassLoader(this.stage.getClass().getClassLoader());
      this.services.forEach(ServiceBean::releaseClassLoader);
   }

   public boolean isSource() {
      return this.stage instanceof ProtoSource;
   }
}
