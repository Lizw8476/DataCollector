package com.streamsets.datacollector.restapi.bean;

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

   public EventDefinitionJson(String type, String description, int version, List<EventFieldDefinitionJson> fields) {
      this.type = type;
      this.description = description;
      this.fields = fields;
   }

   public String getType() {
      return this.type;
   }

   public String getDescription() {
      return this.description;
   }

   public int getVersion() {
      return this.version;
   }

   public List<EventFieldDefinitionJson> getFields() {
      return this.fields;
   }
}
