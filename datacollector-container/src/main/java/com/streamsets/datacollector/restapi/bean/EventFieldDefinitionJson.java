package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class EventFieldDefinitionJson {
   private final String name;
   private final String description;
   private final boolean optional;

   public EventFieldDefinitionJson(String name, String description, boolean optional) {
      this.name = name;
      this.description = description;
      this.optional = optional;
   }

   public String getName() {
      return this.name;
   }

   public String getDescription() {
      return this.description;
   }

   public boolean isOptional() {
      return this.optional;
   }
}
