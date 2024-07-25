package com.streamsets.datacollector.inspector.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.streamsets.datacollector.inspector.HealthCategory;

public class HeathCategoryInfo {
   private final String name;
   private final String fullClassName;
   private final String className;

   public String getName() {
      return this.name;
   }

   public String getFullClassName() {
      return this.fullClassName;
   }

   public String getClassName() {
      return this.className;
   }

   public HeathCategoryInfo(HealthCategory inspector) {
      this.name = inspector.getName();
      this.fullClassName = inspector.getClass().getName();
      this.className = inspector.getClass().getSimpleName();
   }

   @JsonCreator
   public HeathCategoryInfo(@JsonProperty("name") String name, @JsonProperty("fullClassName") String fullClassName, @JsonProperty("className") String className) {
      this.name = name;
      this.fullClassName = fullClassName;
      this.className = className;
   }
}
