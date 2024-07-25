package com.streamsets.datacollector.config;

import com.google.common.base.Preconditions;
import com.streamsets.pipeline.api.StageUpgrader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ServiceDefinition implements PrivateClassLoaderDefinition {
   private final StageLibraryDefinition libraryDefinition;
   private final Class klass;
   private final ClassLoader classLoader;
   private final Class provides;
   private final int version;
   private final String label;
   private final String description;
   private final ConfigGroupDefinition groupDefinition;
   private final List configDefinitions;
   private final boolean privateClassloader;
   private final StageUpgrader upgrader;
   private final Map<String, ConfigDefinition> configDefinitionsMap;

   public ServiceDefinition(StageLibraryDefinition libraryDefinition, Class klass, Class provides, ClassLoader classLoader, int version, String label, String description, ConfigGroupDefinition groupDefinition, List<ConfigDefinition> configDefinitions, boolean privateClassloader, StageUpgrader upgrader) {
      this.libraryDefinition = libraryDefinition;
      this.klass = klass;
      this.provides = provides;
      this.classLoader = (ClassLoader)Preconditions.checkNotNull(classLoader);
      this.version = version;
      this.label = label;
      this.description = description;
      this.groupDefinition = groupDefinition;
      this.configDefinitions = configDefinitions;
      this.privateClassloader = privateClassloader;
      this.upgrader = upgrader;
      this.configDefinitionsMap = new HashMap();
      configDefinitions.forEach((conf) -> {
         this.configDefinitionsMap.put(conf.getName(), conf);
         ModelDefinition modelDefinition = conf.getModel();
         if (modelDefinition != null && modelDefinition.getConfigDefinitions() != null) {
            modelDefinition.getConfigDefinitions().forEach((c) -> {
               this.configDefinitionsMap.put(c.getName(), c);
            });
         }

      });
   }

   public ServiceDefinition(ServiceDefinition def, ClassLoader classLoader) {
      this.libraryDefinition = def.libraryDefinition;
      this.klass = def.klass;
      this.provides = def.provides;
      this.classLoader = (ClassLoader)Preconditions.checkNotNull(classLoader);
      this.version = def.version;
      this.label = def.label;
      this.description = def.description;
      this.groupDefinition = def.groupDefinition;
      this.configDefinitions = def.configDefinitions;
      this.configDefinitionsMap = def.configDefinitionsMap;
      this.privateClassloader = def.privateClassloader;
      this.upgrader = def.upgrader;
   }

   public StageLibraryDefinition getLibraryDefinition() {
      return this.libraryDefinition;
   }

   public Class getKlass() {
      return this.klass;
   }

   public String getClassName() {
      return this.klass.getName();
   }

   public Class getProvides() {
      return this.provides;
   }

   public ConfigGroupDefinition getGroupDefinition() {
      return this.groupDefinition;
   }

   public int getVersion() {
      return this.version;
   }

   public String getName() {
      return this.klass.getName();
   }

   public ClassLoader getStageClassLoader() {
      return this.classLoader;
   }

   public boolean isPrivateClassLoader() {
      return this.privateClassloader;
   }

   public List<ConfigDefinition> getConfigDefinitions() {
      return this.configDefinitions;
   }

   public Map getConfigDefinitionsMap() {
      return this.configDefinitionsMap;
   }

   public String getLabel() {
      return this.label;
   }

   public String getDescription() {
      return this.description;
   }

   public StageUpgrader getUpgrader() {
      return this.upgrader;
   }
}
