package com.streamsets.datacollector.config;

import java.util.List;

public class CompositeConfigDefinition {
   private final String name;
   private final String label;
   private final String description;
   private final String group;
   private final int displayPosition;
   private final List<Config> configs;

   public CompositeConfigDefinition(String name, String label, String description, String group, int displayPosition, List<Config> configs) {
      this.name = name;
      this.label = label;
      this.description = description;
      this.group = group;
      this.displayPosition = displayPosition;
      this.configs = configs;
   }

   public String getName() {
      return this.name;
   }

   public String getLabel() {
      return this.label;
   }

   public String getDescription() {
      return this.description;
   }

   public String getGroup() {
      return this.group;
   }

   public int getDisplayPosition() {
      return this.displayPosition;
   }

   public List<Config> getConfigs() {
      return this.configs;
   }

   public String toString() {
      return "CompositeConfigDefinition{name='" + this.name + '\'' + ", label='" + this.label + '\'' + ", group='" + this.group + '\'' + ", displayPosition=" + this.displayPosition + ", configs=" + this.configs + '}';
   }

   public static class Config {
      private final String name;
      private final String separator;

      public Config(String name, String separator) {
         this.name = name;
         this.separator = separator;
      }

      public String getName() {
         return this.name;
      }

      public String getSeparator() {
         return this.separator;
      }

      public String toString() {
         return "Config{name='" + this.name + '\'' + ", separator='" + this.separator + '\'' + '}';
      }
   }
}
