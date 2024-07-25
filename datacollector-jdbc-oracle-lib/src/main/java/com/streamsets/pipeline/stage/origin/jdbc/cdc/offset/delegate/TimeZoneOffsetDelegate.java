package com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.delegate;

import com.streamsets.pipeline.api.ext.json.JsonDelegate;
import com.streamsets.pipeline.api.ext.json.JsonRule;
import java.util.Map;
import java.util.TimeZone;

public class TimeZoneOffsetDelegate implements JsonDelegate {
   private final JsonRule annotation;

   public TimeZoneOffsetDelegate(JsonRule annotation) {
      this.annotation = annotation;
   }

   public JsonRule annotation() {
      return this.annotation;
   }

   public String serialize(TimeZone value, Map options) {
      return value == null ? null : value.getID();
   }

   public TimeZone deserialize(String value, Map options) {
      return value == null ? TimeZone.getDefault() : TimeZone.getTimeZone(value);
   }
}
