package com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.delegate;

import com.streamsets.pipeline.api.ext.json.JsonDelegate;
import com.streamsets.pipeline.api.ext.json.JsonRule;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.constants.RuntimeConstants;
import java.time.LocalDateTime;
import java.util.Map;

public class LocalDateTimeOffsetDelegate implements JsonDelegate {
   private final JsonRule annotation;

   public LocalDateTimeOffsetDelegate(JsonRule annotation) {
      this.annotation = annotation;
   }

   public JsonRule annotation() {
      return this.annotation;
   }

   public String serialize(LocalDateTime value, Map options) {
      return value == null ? null : value.format(RuntimeConstants.LOCAL_DATETIME_FORMATTER);
   }

   public LocalDateTime deserialize(String value, Map options) {
      return value == null ? null : LocalDateTime.parse(value, RuntimeConstants.LOCAL_DATETIME_FORMATTER);
   }
}
