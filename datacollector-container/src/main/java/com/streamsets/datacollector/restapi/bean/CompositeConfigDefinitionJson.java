package com.streamsets.datacollector.restapi.bean;

import com.streamsets.datacollector.config.CompositeConfigDefinition;
import java.util.List;
import java.util.stream.Collectors;

public class CompositeConfigDefinitionJson {
   private final CompositeConfigDefinition compositeConfigDefinition;
   private final List<ConfigJson> configs;

   public CompositeConfigDefinitionJson(CompositeConfigDefinition compositeConfigDefinition) {
      this.compositeConfigDefinition = compositeConfigDefinition;
      this.configs = compositeConfigDefinition.getConfigs().stream().map((x$0) -> {
         return new ConfigJson(x$0);
      }).collect(Collectors.toList());
   }

   public String getName() {
      return this.compositeConfigDefinition.getName();
   }

   public String getLabel() {
      return this.compositeConfigDefinition.getLabel();
   }

   public String getDescription() {
      return this.compositeConfigDefinition.getDescription();
   }

   public String getGroup() {
      return this.compositeConfigDefinition.getGroup();
   }

   public int getDisplayPosition() {
      return this.compositeConfigDefinition.getDisplayPosition();
   }

   public List getConfigs() {
      return this.configs;
   }

   public class ConfigJson {
      private final CompositeConfigDefinition.Config config;

      public ConfigJson(CompositeConfigDefinition.Config config) {
         this.config = config;
      }

      public String getName() {
         return this.config.getName();
      }

      public String getSeparator() {
         return this.config.getSeparator();
      }
   }
}
