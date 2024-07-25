package com.streamsets.datacollector.config;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.streamsets.pipeline.api.ConnectionDef;
import com.streamsets.pipeline.api.ConnectionEngine;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class ConnectionDefinition {
   private final ConnectionDef connectionDef;
   private final int version;
   private final String label;
   private final String description;
   private final String type;
   private final List configDefinitions;
   private final Map configDefinitionsMap;
   private final ConfigGroupDefinition configGroupDefinition;
   private final String yamlUpgrader;
   private final ConnectionEngine[] supportedEngines;
   private final ClassLoader classLoader;

   public ConnectionDefinition(ConnectionDefinition def) {
      this.connectionDef = def.connectionDef;
      this.version = def.version;
      this.label = def.label;
      this.description = def.description;
      this.type = def.type;
      this.configDefinitions = def.configDefinitions;
      this.configDefinitionsMap = def.configDefinitionsMap;
      this.configGroupDefinition = def.configGroupDefinition;
      this.yamlUpgrader = def.yamlUpgrader.isEmpty() ? null : def.yamlUpgrader;
      this.supportedEngines = def.supportedEngines;
      this.classLoader = def.classLoader;
   }

   public ConnectionDefinition(ConnectionDef connectionDef, int version, String label, String description, String type, List configDefinitions, ConfigGroupDefinition configGroupDefinition, String yamlUpgrader, ConnectionEngine[] supportedEngines, ClassLoader classloader) {
      this.connectionDef = connectionDef;
      this.version = version;
      this.label = label;
      this.description = description;
      this.type = type;
      this.configDefinitions = configDefinitions;
      this.configDefinitionsMap = new HashMap();
      this.configGroupDefinition = configGroupDefinition;
      Iterator var11 = configDefinitions.iterator();

      while(true) {
         ModelDefinition modelDefinition;
         do {
            do {
               if (!var11.hasNext()) {
                  this.yamlUpgrader = yamlUpgrader;
                  this.supportedEngines = supportedEngines;
                  this.classLoader = classloader;
                  return;
               }

               ConfigDefinition conf = (ConfigDefinition)var11.next();
               this.configDefinitionsMap.put(conf.getName(), conf);
               modelDefinition = conf.getModel();
            } while(modelDefinition == null);
         } while(modelDefinition.getConfigDefinitions() == null);

         Iterator var14 = modelDefinition.getConfigDefinitions().iterator();

         while(var14.hasNext()) {
            ConfigDefinition configDefinition = (ConfigDefinition)var14.next();
            this.configDefinitionsMap.put(configDefinition.getName(), configDefinition);
         }
      }
   }

   public String getName() {
      return this.label;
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

   public String getUpgrader() {
      return this.yamlUpgrader;
   }

   public List getConfigDefinitions() {
      return this.configDefinitions;
   }

   public ConfigDefinition getConfigDefinition(String configName) {
      return (ConfigDefinition)this.configDefinitionsMap.get(configName);
   }

   public ConfigGroupDefinition getConfigGroupDefinition() {
      return this.configGroupDefinition;
   }

   @JsonIgnore
   public Map getConfigDefinitionsMap() {
      return this.configDefinitionsMap;
   }

   public String toString() {
      return Utils.format("ConnectionDefinition[name='{}' version='{}' type='{}' supported engines='{}']", new Object[]{this.getName(), this.getVersion(), this.getType(), this.supportedEngines});
   }

   public ConnectionEngine[] getSupportedEngines() {
      return this.supportedEngines;
   }

   public ClassLoader getClassLoader() {
      return this.classLoader;
   }
}
