package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.Label;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

public enum ZonedDateTimeFormat implements Label {
   ISO_OFFSET_DATE_TIME("yyyy-MM-dd'T'HH:mm:ssX"),
   ISO_ZONED_DATE_TIME("yyyy-MM-dd'T'HH:mm:ssX[VV]"),
   OTHER("Other ...");

   private final String label;
   private DateTimeFormatter formatter;

   private ZonedDateTimeFormat(String label) {
      this.label = label;
      switch (label) {
         case "yyyy-MM-dd'T'HH:mm:ssX":
            this.formatter = DateTimeFormatter.ISO_OFFSET_DATE_TIME;
            break;
         case "yyyy-MM-dd'T'HH:mm:ssX[VV]":
            this.formatter = DateTimeFormatter.ISO_ZONED_DATE_TIME;
            break;
         default:
            this.formatter = null;
      }

   }

   public String getLabel() {
      return this.label;
   }

   public Optional getFormatter() {
      return Optional.ofNullable(this.formatter);
   }

   // $FF: synthetic method
   private static ZonedDateTimeFormat[] $values() {
      return new ZonedDateTimeFormat[]{ISO_OFFSET_DATE_TIME, ISO_ZONED_DATE_TIME, OTHER};
   }
}
