package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class EventFieldDefinitionJson {
   private String name;
   private String description;
   private boolean optional;

   public String getName() {
      return this.name;
   }

   public void setName(String name) {
      this.name = name;
   }

   public String getDescription() {
      return this.description;
   }

   public void setDescription(String description) {
      this.description = description;
   }

   public boolean isOptional() {
      return this.optional;
   }

   public void setOptional(boolean optional) {
      this.optional = optional;
   }
}
