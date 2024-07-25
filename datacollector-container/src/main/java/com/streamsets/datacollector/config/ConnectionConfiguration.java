package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class ConnectionConfiguration implements Serializable, UserConfigurable {
   private String type;
   private int version;
   private final List configuration;
   private final Map configurationMap;

   public ConnectionConfiguration(String type, int version, List configuration) {
      this.type = type;
      this.version = version;
      this.configuration = new ArrayList();
      this.configurationMap = new HashMap();
      this.setConfig(configuration);
   }

   public String getType() {
      return this.type;
   }

   public void setType(String type) {
      this.type = type;
   }

   public int getVersion() {
      return this.version;
   }

   public void setVersion(int version) {
      this.version = version;
   }

   public List getConfiguration() {
      return new ArrayList(this.configuration);
   }

   public Config getConfig(String name) {
      return (Config)this.configurationMap.get(name);
   }

   public void setConfig(List configList) {
      this.configuration.clear();
      this.configuration.addAll(configList);
      this.configurationMap.clear();
      Iterator var2 = this.configuration.iterator();

      while(var2.hasNext()) {
         Config conf = (Config)var2.next();
         this.configurationMap.put(conf.getName(), conf);
      }

   }

   public void addConfig(Config config) {
      Config prevConfig = (Config)this.configurationMap.put(config.getName(), config);
      if (prevConfig != null) {
         this.configuration.remove(prevConfig);
      }

      this.configuration.add(config);
   }

   public String toString() {
      return Utils.format("ConnectionConfiguration[type='{}' version='{}']", new Object[]{this.getType(), this.getVersion()});
   }
}
