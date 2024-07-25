package com.streamsets.pipeline.api.ext.json.delegate;

import com.streamsets.pipeline.api.ext.json.JsonDelegate;
import com.streamsets.pipeline.api.ext.json.JsonRule;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

public class ZonedDateTimeDelegate implements JsonDelegate<ZonedDateTime> {
   private final JsonRule annotation;

   public ZonedDateTimeDelegate(JsonRule annotation) {
      this.annotation = annotation;
   }

   public JsonRule annotation() {
      return this.annotation;
   }

   public String serialize(ZonedDateTime value, Map options) {
      return value == null ? null : this.getFormatter(options).format(value);
   }

   public ZonedDateTime deserialize(String value, Map options) {
      return ZonedDateTime.parse(value, this.getFormatter(options));
   }

   private final DateTimeFormatter getFormatter(Map options) {
      DateTimeFormatter formatter;
      if (this.isEmpty(this.annotation.pattern())) {
         String pattern = this.getPattern(options);
         formatter = pattern == null ? DateTimeFormatter.ISO_DATE_TIME : DateTimeFormatter.ofPattern(pattern);
      } else {
         formatter = DateTimeFormatter.ofPattern(this.annotation.pattern());
      }

      return formatter;
   }
}
