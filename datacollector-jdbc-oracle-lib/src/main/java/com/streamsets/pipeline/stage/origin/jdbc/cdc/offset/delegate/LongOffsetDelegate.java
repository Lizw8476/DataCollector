package com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.delegate;

import com.streamsets.pipeline.api.ext.json.JsonDelegate;
import com.streamsets.pipeline.api.ext.json.JsonRule;
import java.util.Map;

public class LongOffsetDelegate implements JsonDelegate {
   private final JsonRule annotation;

   public LongOffsetDelegate(JsonRule annotation) {
      this.annotation = annotation;
   }

   public JsonRule annotation() {
      return this.annotation;
   }

   public String serialize(Long value, Map options) {
      return value == null ? null : value.toString();
   }

   public Long deserialize(String value, Map options) {
      return value == null ? null : Long.parseLong(value);
   }
}
