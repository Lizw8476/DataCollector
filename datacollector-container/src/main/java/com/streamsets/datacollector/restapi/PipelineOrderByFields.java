package com.streamsets.datacollector.restapi;

public enum PipelineOrderByFields {
   NAME("name"),
   TITLE("title"),
   LAST_MODIFIED("lastModified"),
   CREATED("created"),
   CREATOR("creator"),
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
      return new PipelineOrderByFields[]{NAME, TITLE, LAST_MODIFIED, CREATED, CREATOR, STATUS};
   }
}
