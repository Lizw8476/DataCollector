package com.streamsets.datacollector.config;

import com.streamsets.pipeline.api.ExplorerConfigDef;
import java.util.List;
import java.util.Map;

public class ExplorerConfigDefinition {
   private final String id;
   private final String label;
   private final String description;
   private final String explorerType;
   private final String nextExplorer;
   private final String binding;
   private final Map<String, String> setConfigsWith;
   private final Map<String, List<String>> fixSearchWith;
   private Map<String, List<ConfigDefinition>> positionAt;
   private final String schemaElement;
   private final String location;
   private final boolean upTruncate;
   private final int additionalDepth;
   private final List<String> configSchemaAttributes;
   private final List<String> explorerSchemaAttributes;

   public ExplorerConfigDefinition(String id, String label, String description, String explorerType, String nextExplorer,
                                   ExplorerConfigDef.Binding binding, Map<String, String> setConfigsWith, Map<String, List<String>> fixedForSearch, String schemaElement,
                                   ExplorerConfigDef.Location location, boolean upTruncate, int additionalDepth,
                                   List<String> configSchemaAttributes, List<String> explorerSchemaAttributes) {
      this.id = id;
      this.label = label;
      this.description = description;
      this.explorerType = explorerType;
      this.nextExplorer = nextExplorer;
      this.binding = binding.name();
      this.setConfigsWith = setConfigsWith;
      this.fixSearchWith = fixedForSearch;
      this.schemaElement = schemaElement;
      this.location = location.name();
      this.upTruncate = upTruncate;
      this.additionalDepth = additionalDepth;
      this.configSchemaAttributes = configSchemaAttributes;
      this.explorerSchemaAttributes = explorerSchemaAttributes;
   }

   public String getId() {
      return this.id;
   }

   public String getLabel() {
      return this.label;
   }

   public String getDescription() {
      return this.description;
   }

   public String getExplorerType() {
      return this.explorerType;
   }

   public String getNextExplorer() {
      return this.nextExplorer;
   }

   public String getBinding() {
      return this.binding;
   }

   public Map<String, String> getSetConfigsWith() {
      return this.setConfigsWith;
   }

   public Map getFixSearchWith() {
      return this.fixSearchWith;
   }

   public void setPositionAt(Map positionAt) {
      this.positionAt = positionAt;
   }

   public Map<String, List<ConfigDefinition>> getPositionAt() {
      return this.positionAt;
   }

   public String getSchemaElement() {
      return this.schemaElement;
   }

   public String getLocation() {
      return this.location;
   }

   public boolean isUpTruncate() {
      return this.upTruncate;
   }

   public int getAdditionalDepth() {
      return this.additionalDepth;
   }

   public List getConfigSchemaAttributes() {
      return this.configSchemaAttributes;
   }

   public List getExplorerSchemaAttributes() {
      return this.explorerSchemaAttributes;
   }
}
