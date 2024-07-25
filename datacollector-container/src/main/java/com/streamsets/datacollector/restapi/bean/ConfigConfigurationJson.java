package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.pipeline.api.Config;
import com.streamsets.pipeline.api.impl.Utils;

public class ConfigConfigurationJson {
   private final Config config;

   public ConfigConfigurationJson(@JsonProperty("name") String name, @JsonProperty("value") Object value) {
      this.config = new Config(name, value);
   }

   public ConfigConfigurationJson(Config config) {
      Utils.checkNotNull(config, "configConfiguration");
      this.config = config;
   }

   public String getName() {
      return this.config.getName();
   }

   public Object getValue() {
      return this.config.getValue();
   }

   @JsonIgnore
   public Config getConfigConfiguration() {
      return this.config;
   }
}
