package com.streamsets.datacollector.restapi.bean;

import com.streamsets.datacollector.config.ConfigDefinition;
import com.streamsets.datacollector.config.ConfigGroupDefinition;
import com.streamsets.datacollector.config.ConnectionDefinition;
import com.streamsets.pipeline.api.ConnectionEngine;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ConnectionDefinitionJson {
   private final int version;
   private final String label;
   private final String description;
   private final String type;
   private final List<ConfigDefinition> configDefinitions;
   private final ConfigGroupDefinition configGroupDefinition;
   private final String yamlUpgrader;
   private final ConnectionEngine[] supportedEngines;
   private final Set verifierDefinitions;

   public ConnectionDefinitionJson(ConnectionDefinition connection, Set verifiers) {
      this.version = connection.getVersion();
      this.label = connection.getLabel();
      this.description = connection.getDescription();
      this.type = connection.getType();
      this.configDefinitions = connection.getConfigDefinitions();
      this.configGroupDefinition = connection.getConfigGroupDefinition();
      this.yamlUpgrader = connection.getUpgrader();
      this.supportedEngines = connection.getSupportedEngines();
      this.verifierDefinitions = new HashSet(verifiers);
   }

   public int getVersion() {
      return this.version;
   }

   public String getLabel() {
      return this.label;
   }

   public String getDescription() {
      return this.description;
   }

   public String getType() {
      return this.type;
   }

   public List getConfigDefinitions() {
      return this.configDefinitions;
   }

   public ConfigGroupDefinition getConfigGroupDefinition() {
      return this.configGroupDefinition;
   }

   public String getYamlUpgrader() {
      return this.yamlUpgrader;
   }

   public ConnectionEngine[] getSupportedEngines() {
      return this.supportedEngines;
   }

   public Set getVerifierDefinitions() {
      return this.verifierDefinitions;
   }
}
