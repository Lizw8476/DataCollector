package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.streamsets.datacollector.config.ExplorerConfigDefinition;
import java.util.List;
import java.util.Map;

public class ExplorerConfigDefinitionJson {
   private final ExplorerConfigDefinition def;

   public ExplorerConfigDefinitionJson(ExplorerConfigDefinition def) {
      this.def = def;
   }

   public String getId() {
      return this.def.getId();
   }

   public String getLabel() {
      return this.def.getLabel();
   }

   public String getDescription() {
      return this.def.getDescription();
   }

   public String getExplorerType() {
      return this.def.getExplorerType();
   }

   public String getNextExplorer() {
      return this.def.getNextExplorer();
   }

   public String getBinding() {
      return this.def.getBinding();
   }

   @JsonInclude(Include.NON_NULL)
   public Map<String, String> getSetConfigsWith() {
      return this.def.getSetConfigsWith();
   }

   @JsonInclude(Include.NON_NULL)
   public Map getFixSearchWith() {
      return this.def.getFixSearchWith();
   }

   @JsonInclude(Include.NON_NULL)
   public Map getPositionAt() {
      return this.def.getPositionAt();
   }

   public String getSchemaElement() {
      return this.def.getSchemaElement();
   }

   public String getLocation() {
      return this.def.getLocation();
   }

   public boolean isUpTruncate() {
      return this.def.isUpTruncate();
   }

   public int getAdditionalDepth() {
      return this.def.getAdditionalDepth();
   }

   public List getConfigSchemaAttributes() {
      return this.def.getConfigSchemaAttributes();
   }

   public List getExplorerSchemaAttributes() {
      return this.def.getExplorerSchemaAttributes();
   }
}
