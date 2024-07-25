package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import java.util.List;
import java.util.Map;

public class ExplorerSchemaJson {
   private List<ElementJson> schema;
   private Map<String, String> elementIconMap;
   public List<ElementJson> getSchema() {
      return this.schema;
   }

   public ExplorerSchemaJson setSchema(List schema) {
      this.schema = schema;
      return this;
   }

   public Map<String, String> getElementIconMap() {
      return this.elementIconMap;
   }

   public ExplorerSchemaJson setElementIconMap(Map<String, String> elementIconMap) {
      this.elementIconMap = elementIconMap;
      return this;
   }

   public static class SetJson extends ElementJson {
      private List<Object> elements;

      public List<Object> getElements() {
         return this.elements;
      }

      public SetJson setElements(List<Object> elements) {
         this.elements = elements;
         return this;
      }
   }

   public static class AtomJson extends ElementJson {
   }

   @JsonTypeInfo(
      use = JsonTypeInfo.Id.NAME,
      property = "type"
   )
   @JsonSubTypes({@JsonSubTypes.Type(
   value = AtomJson.class,
   name = "atom"
), @JsonSubTypes.Type(
   value = SetJson.class,
   name = "set"
)})
   public abstract static class ElementJson {
      private String name;
      private String icon;
      private Map<String, String> additionalNamesIcons;

      public String getName() {
         return this.name;
      }

      public ElementJson setName(String name) {
         this.name = name;
         return this;
      }

      public String getIcon() {
         return this.icon;
      }

      public ElementJson setIcon(String icon) {
         this.icon = icon;
         return this;
      }

      public Map<String, String> getAdditionalNamesIcons() {
         return this.additionalNamesIcons;
      }

      public ElementJson setAdditionalNamesIcons(Map<String, String> additionalNamesIcons) {
         this.additionalNamesIcons = additionalNamesIcons;
         return this;
      }
   }
}
