package com.streamsets.datacollector.client.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import java.util.Map;

public class ExplorerConfigDefinitionJson {
   private String id;
   private String label;
   private String description;
   private String explorerType;
   private String nextExplorer;
   private String binding;
   private Map setConfigsWith;
   private Map fixSearchWith;
   private Map positionAt;
   private String schemaElement;
   private String location;
   private boolean upTruncate;
   private int additionalDepth;
   private List configSchemaAttributes;
   private List explorerSchemaAttributes;

   public String getId() {
      return this.id;
   }

   public ExplorerConfigDefinitionJson setId(String id) {
      this.id = id;
      return this;
   }

   public String getLabel() {
      return this.label;
   }

   public ExplorerConfigDefinitionJson setLabel(String label) {
      this.label = label;
      return this;
   }

   public String getDescription() {
      return this.description;
   }

   public ExplorerConfigDefinitionJson setDescription(String description) {
      this.description = description;
      return this;
   }

   public String getExplorerType() {
      return this.explorerType;
   }

   public ExplorerConfigDefinitionJson setExplorerType(String explorerType) {
      this.explorerType = explorerType;
      return this;
   }

   public String getNextExplorer() {
      return this.nextExplorer;
   }

   public ExplorerConfigDefinitionJson setNextExplorer(String nextExplorer) {
      this.nextExplorer = nextExplorer;
      return this;
   }

   public String getBinding() {
      return this.binding;
   }

   public ExplorerConfigDefinitionJson setBinding(String binding) {
      this.binding = binding;
      return this;
   }

   @JsonInclude(JsonInclude.Include.NON_NULL)
   public Map getSetConfigsWith() {
      return this.setConfigsWith;
   }

   public ExplorerConfigDefinitionJson setSetConfigsWith(Map setConfigsWith) {
      this.setConfigsWith = setConfigsWith;
      return this;
   }

   @JsonInclude(JsonInclude.Include.NON_NULL)
   public Map getFixSearchWith() {
      return this.fixSearchWith;
   }

   public ExplorerConfigDefinitionJson setFixSearchWith(Map fixSearchWith) {
      this.fixSearchWith = fixSearchWith;
      return this;
   }

   @JsonInclude(JsonInclude.Include.NON_NULL)
   public Map getPositionAt() {
      return this.positionAt;
   }

   public ExplorerConfigDefinitionJson setPositionAt(Map positionAt) {
      this.positionAt = positionAt;
      return this;
   }

   public String getSchemaElement() {
      return this.schemaElement;
   }

   public ExplorerConfigDefinitionJson setSchemaElement(String schemaElement) {
      this.schemaElement = schemaElement;
      return this;
   }

   public String getLocation() {
      return this.location;
   }

   public ExplorerConfigDefinitionJson setLocation(String location) {
      this.location = location;
      return this;
   }

   public boolean isUpTruncate() {
      return this.upTruncate;
   }

   public ExplorerConfigDefinitionJson setUpTruncate(boolean upTruncate) {
      this.upTruncate = upTruncate;
      return this;
   }

   public int getAdditionalDepth() {
      return this.additionalDepth;
   }

   public ExplorerConfigDefinitionJson setAdditionalDepth(int additionalDepth) {
      this.additionalDepth = additionalDepth;
      return this;
   }

   public List getConfigSchemaAttributes() {
      return this.configSchemaAttributes;
   }

   public ExplorerConfigDefinitionJson setConfigSchemaAttributes(List configSchemaAttributes) {
      this.configSchemaAttributes = configSchemaAttributes;
      return this;
   }

   public List getExplorerSchemaAttributes() {
      return this.explorerSchemaAttributes;
   }

   public ExplorerConfigDefinitionJson setExplorerSchemaAttributes(List explorerSchemaAttributes) {
      this.explorerSchemaAttributes = explorerSchemaAttributes;
      return this;
   }
}
