package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.companion;

import com.streamsets.pipeline.api.ext.json.JsonDelegate;
import com.streamsets.pipeline.api.ext.json.JsonRule;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Map;

public class LocalDateTimeDelegate implements JsonDelegate<LocalDateTime> {
   private final JsonRule annotation;

   public LocalDateTimeDelegate(JsonRule annotation) {
      this.annotation = annotation;
   }

   public JsonRule annotation() {
      return this.annotation;
   }

   public String serialize(LocalDateTime value, Map options) {
      return value == null ? null : String.valueOf(value.atZone(this.getZoneId(options)).toEpochSecond());
   }

   public LocalDateTime deserialize(String value, Map options) {
      return value == null ? null : LocalDateTime.ofInstant(Instant.ofEpochSecond(Long.parseLong(value)), this.getZoneId(options));
   }

   private final ZoneId getZoneId(Map options) {
      Object zoneId = this.findOption(options, "zoneId");
      return zoneId == null ? ZoneId.systemDefault() : (ZoneId)zoneId;
   }

   public interface Parameters {
      String ZONE_ID = "zoneId";
   }
}
