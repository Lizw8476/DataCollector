package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.config.ConnectionConfiguration;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.List;

public class ConnectionConfigurationJson {
   private final ConnectionConfiguration connectionConfiguration;

   @JsonCreator
   public ConnectionConfigurationJson(@JsonProperty("type") String type, @JsonProperty("version") String version, @JsonProperty("configuration") List<ConfigConfigurationJson> configuration) {
      this.connectionConfiguration = new ConnectionConfiguration(type, Integer.parseInt(version), BeanHelper.unwrapConfigConfiguration(configuration));
   }

   public ConnectionConfigurationJson(ConnectionConfiguration connectionConfiguration) {
      Utils.checkNotNull(connectionConfiguration, "connectionConfiguration");
      this.connectionConfiguration = connectionConfiguration;
   }

   public String getType() {
      return this.connectionConfiguration.getType();
   }

   public String getVersion() {
      return Integer.toString(this.connectionConfiguration.getVersion());
   }

   public List getConfiguration() {
      return BeanHelper.wrapConfigConfiguration(this.connectionConfiguration.getConfiguration());
   }

   public ConfigConfigurationJson getConfig(String name) {
      return BeanHelper.wrapConfigConfiguration(this.connectionConfiguration.getConfig(name));
   }

   @JsonIgnore
   public ConnectionConfiguration getConnectionConfiguration() {
      return this.connectionConfiguration;
   }
}
