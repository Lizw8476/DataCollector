package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.config.ServiceConfiguration;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.List;

public class ServiceConfigurationJson {
   private final ServiceConfiguration serviceConfiguration;

   @JsonCreator
   public ServiceConfigurationJson(
           @JsonProperty("service") String service, @JsonProperty("serviceVersion") int serviceVersion, @JsonProperty("configuration") List<ConfigConfigurationJson> configuration) {
      Class serviceKlass = null;

      try {
         serviceKlass = Class.forName(service);
      } catch (ClassNotFoundException var6) {
         throw new RuntimeException("Unknown service class", var6);
      }

      this.serviceConfiguration = new ServiceConfiguration(serviceKlass, serviceVersion, BeanHelper.unwrapConfigConfiguration(configuration));
   }

   public ServiceConfigurationJson(ServiceConfiguration serviceConfiguration) {
      Utils.checkNotNull(serviceConfiguration, "serviceConfiguration");
      this.serviceConfiguration = serviceConfiguration;
   }

   public String getService() {
      return this.serviceConfiguration.getService().getName();
   }

   public int getServiceVersion() {
      return this.serviceConfiguration.getServiceVersion();
   }

   public List<ConfigConfigurationJson> getConfiguration() {
      return BeanHelper.wrapConfigConfiguration(this.serviceConfiguration.getConfiguration());
   }

   @JsonIgnore
   public ServiceConfiguration getServiceConfiguration() {
      return this.serviceConfiguration;
   }
}
