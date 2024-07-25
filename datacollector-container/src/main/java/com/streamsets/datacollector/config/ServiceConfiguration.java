package com.streamsets.datacollector.config;

import com.streamsets.datacollector.restapi.bean.ConfigConfigurationJson;
import com.streamsets.pipeline.api.Config;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ServiceConfiguration implements UserConfigurable {
   private final Class service;
   private int serviceVersion;
   private List<Config> configuration;
   private Map<String, Config> configMap;

   public ServiceConfiguration(Class service, int serviceVersion, List configuration) {
      this.service = service;
      this.serviceVersion = serviceVersion;
      this.configuration = configuration;
      this.setConfig(configuration);
   }

   public Class getService() {
      return this.service;
   }

   public int getServiceVersion() {
      return this.serviceVersion;
   }

   public void setServiceVersion(int version) {
      this.serviceVersion = version;
   }

   public Config getConfig(String name) {
      return (Config)this.configMap.get(name);
   }

   public void addConfig(Config config) {
      Config prevConfig = (Config)this.configMap.put(config.getName(), config);
      if (prevConfig != null) {
         this.configuration.remove(prevConfig);
      }

      this.configuration.add(config);
   }

   public List<Config> getConfiguration() {
      return new ArrayList(this.configuration);
   }

   public void setConfig(List configList) {
      this.configuration = configList;
      this.configMap = (Map)this.configuration.stream().collect(Collectors.toMap(Config::getName, (c) -> {
         return c;
      }));
   }
}
