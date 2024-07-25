package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.streamsets.systemexplorer.api.ExplorerSchema;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class ExplorerSchemaJson {
   private final List<ElementJson> schema;
   private final Map<String, String> elementIconMap;

   private static ElementJson convert(ExplorerSchema.Element element) {
      if (element.asAtom().isPresent()) {
         return new AtomJson((ExplorerSchema.Atom)element.asAtom().get());
      } else if (element.asSet().isPresent()) {
         return new SetJson((ExplorerSchema.Set)element.asSet().get());
      } else {
         throw new IllegalArgumentException(String.format("Unexpected ExplorerSchema.Element '%s'", element.getClass().getSimpleName()));
      }
   }

   private static List<ElementJson> convert(List<ExplorerSchema.Element> elements) {
      return (List)elements.stream().map(ExplorerSchemaJson::convert).collect(Collectors.toList());
   }

   Map<String, String> collectElementIcons(ExplorerSchema.Element element, Map<String, String> elementIconMap) {
      if (!element.getIcon().isEmpty()) {
         elementIconMap.put(element.getName(), element.getIcon());
      }

      element.asSet().ifPresent((set) -> {
         set.getElements().forEach((e) -> {
            this.collectElementIcons(e, elementIconMap);
         });
      });
      return elementIconMap;
   }

   public ExplorerSchemaJson(ExplorerSchema def) {
      this.schema = convert(def.getRoot().getElements());
      this.elementIconMap = this.collectElementIcons(def.getRoot(), new HashMap());
   }

   public List getSchema() {
      return this.schema;
   }

   @JsonInclude(Include.NON_EMPTY)
   public Map getElementIconMap() {
      return this.elementIconMap;
   }

   public static class AtomJson extends ElementJson {
      public AtomJson(ExplorerSchema.Atom atom) {
         super(atom);
      }
   }

   public static class SetJson extends ElementJson {
      private final List<ElementJson> elements;

      public SetJson(ExplorerSchema.Set set) {
         super(set);
         this.elements = ExplorerSchemaJson.convert(set.getElements());
      }

      public List getElements() {
         return this.elements;
      }
   }

   public abstract static class ElementJson {
      private final ExplorerSchema.Element element;

      public ElementJson(ExplorerSchema.Element element) {
         this.element = element;
      }

      public String getType() {
         return this.element.asAtom().isPresent() ? "atom" : "set";
      }

      public String getName() {
         return this.element.getName();
      }

      public String getIcon() {
         return this.element.getIcon();
      }

      public Map getAdditionalNamesIcons() {
         return this.element.getAdditionalNamesIcons();
      }
   }
}
