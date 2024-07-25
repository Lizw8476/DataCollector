package com.streamsets.datacollector.event.dto;

public class RuntimeInfoAttribute {
   private String id;
   private String label;
   private String value;

   public RuntimeInfoAttribute() {
   }

   public RuntimeInfoAttribute(String id, String label, String value) {
      this.id = id;
      this.label = label;
      this.value = value;
   }

   public String getId() {
      return this.id;
   }

   public void setId(String id) {
      this.id = id;
   }

   public String getLabel() {
      return this.label;
   }

   public void setLabel(String label) {
      this.label = label;
   }

   public String getValue() {
      return this.value;
   }

   public void setValue(String value) {
      this.value = value;
   }
}
