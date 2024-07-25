package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(
   ignoreUnknown = true
)
public class EventDefinitionJson {
   private String type;
   private String description;
   private int version;
   private List<EventFieldDefinitionJson> fields;

   public String getType() {
      return this.type;
   }

   public void setType(String type) {
      this.type = type;
   }

   public String getDescription() {
      return this.description;
   }

   public void setDescription(String description) {
      this.description = description;
   }

   public int getVersion() {
      return this.version;
   }

   public void setVersion(int version) {
      this.version = version;
   }

   public List<EventFieldDefinitionJson> getFields() {
      return this.fields;
   }

   public void setFields(List<EventFieldDefinitionJson> fields) {
      this.fields = fields;
   }
}
