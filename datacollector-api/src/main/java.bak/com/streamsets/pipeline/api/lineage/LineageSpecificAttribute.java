package com.streamsets.pipeline.api.lineage;

import com.streamsets.pipeline.api.Label;

public enum LineageSpecificAttribute implements Label {
   DESCRIPTION("description"),
   ENDPOINT_TYPE("endPointType"),
   ENTITY_NAME("entityName"),
   TAGS("tags"),
   PROPERTIES("properties");

   private String label;

   private LineageSpecificAttribute(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static LineageSpecificAttribute[] $values() {
      return new LineageSpecificAttribute[]{DESCRIPTION, ENDPOINT_TYPE, ENTITY_NAME, TAGS, PROPERTIES};
   }
}
