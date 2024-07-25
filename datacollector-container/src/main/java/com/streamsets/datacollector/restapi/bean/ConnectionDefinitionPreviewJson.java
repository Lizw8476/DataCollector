package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.streamsets.datacollector.definition.ConnectionVerifierDefinition;
import java.util.List;

public class ConnectionDefinitionPreviewJson {
   private String version;
   private String type;
   private List<ConfigConfigurationJson> configuration;
   private ConnectionVerifierDefinition verifierDefinition;
   @JsonIgnore
   public String connectionId;

   public ConnectionDefinitionPreviewJson() {
   }

   public ConnectionDefinitionPreviewJson(String version, String type, List<ConfigConfigurationJson> configuration, ConnectionVerifierDefinition verifierDefinition) {
      this.version = version;
      this.type = type;
      this.configuration = configuration;
      this.verifierDefinition = verifierDefinition;
   }

   public String getVersion() {
      return this.version;
   }

   public void setVersion(String version) {
      this.version = version;
   }

   public String getType() {
      return this.type;
   }

   public void setType(String type) {
      this.type = type;
   }

   public List<ConfigConfigurationJson> getConfiguration() {
      return this.configuration;
   }

   public void setConfiguration(List<ConfigConfigurationJson> configuration) {
      this.configuration = configuration;
   }

   public String getConnectionId() {
      return this.connectionId;
   }

   public void setConnectionId(String connectionId) {
      this.connectionId = connectionId;
   }

   public ConnectionVerifierDefinition getVerifierDefinition() {
      return this.verifierDefinition;
   }

   public void setVerifierDefinition(ConnectionVerifierDefinition verifierDefinition) {
      this.verifierDefinition = verifierDefinition;
   }

   public String getVerifierStageName() {
      return this.verifierDefinition.getVerifierClass().replace(".", "_");
   }
}
