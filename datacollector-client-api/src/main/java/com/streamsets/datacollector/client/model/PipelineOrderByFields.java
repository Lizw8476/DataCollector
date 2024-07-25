package com.streamsets.datacollector.client.model;

public enum PipelineOrderByFields {
   NAME("name"),
   LAST_MODIFIED("lastModified"),
   CREATED("created"),
   STATUS("status");

   private String fieldName;

   private PipelineOrderByFields(String fieldName) {
      this.fieldName = fieldName;
   }

   public String getFieldName() {
      return this.fieldName;
   }

   // $FF: synthetic method
   private static PipelineOrderByFields[] $values() {
      return new PipelineOrderByFields[]{NAME, LAST_MODIFIED, CREATED, STATUS};
   }
}
