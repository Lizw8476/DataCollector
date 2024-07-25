package com.streamsets.datacollector.client.model;

import java.util.List;

public class CompositeConfigDefinitionJson {
   private String name;
   private String label;
   private String description;
   private String group;
   private int displayPosition;
   private List<ConfigJson> configs;

   public String getName() {
      return this.name;
   }

   public CompositeConfigDefinitionJson setName(String name) {
      this.name = name;
      return this;
   }

   public String getLabel() {
      return this.label;
   }

   public CompositeConfigDefinitionJson setLabel(String label) {
      this.label = label;
      return this;
   }

   public String getDescription() {
      return this.description;
   }

   public CompositeConfigDefinitionJson setDescription(String description) {
      this.description = description;
      return this;
   }

   public String getGroup() {
      return this.group;
   }

   public CompositeConfigDefinitionJson setGroup(String group) {
      this.group = group;
      return this;
   }

   public int getDisplayPosition() {
      return this.displayPosition;
   }

   public CompositeConfigDefinitionJson setDisplayPosition(int displayPosition) {
      this.displayPosition = displayPosition;
      return this;
   }

   public List<ConfigJson> getConfigs() {
      return this.configs;
   }

   public CompositeConfigDefinitionJson setConfigs(List<ConfigJson> configs) {
      this.configs = configs;
      return this;
   }

   public static class ConfigJson {
      private String name;
      private String separator;

      public String getName() {
         return this.name;
      }

      public ConfigJson setName(String name) {
         this.name = name;
         return this;
      }

      public String getSeparator() {
         return this.separator;
      }

      public ConfigJson setSeparator(String separator) {
         this.separator = separator;
         return this;
      }
   }
}
