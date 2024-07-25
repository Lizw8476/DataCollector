package com.streamsets.datacollector.restapi.bean;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.streamsets.pipeline.api.Field;

public class FieldJson {
   private final Field field;

   public FieldJson(Field field) {
      this.field = field;
   }

   @JsonIgnore
   public Field getField() {
      return this.field;
   }
}
