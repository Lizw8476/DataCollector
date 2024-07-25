package com.streamsets.pipeline.stage.teradata.destination.definitions;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.stage.config.definitions.StringFieldConverter;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

public interface TeradataStringFieldConverter extends StringFieldConverter {
   DateTimeFormatter TERADATA_ZONED_DATETIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSXXX");
   StringFieldConverter ZONED_DATETIME_CONVERTER = new StringFieldConverter() {
      public Field toStringField(Stage.Context context, Field field) {
         return Field.create(TeradataStringFieldConverter.TERADATA_ZONED_DATETIME_FORMATTER.format(field.getValueAsZonedDateTime()));
      }

      public Field fromStringField(Stage.Context context, String field, Field.Type type) {
         return Field.createZonedDateTime(field == null ? null : ZonedDateTime.parse(field, TeradataStringFieldConverter.TERADATA_ZONED_DATETIME_FORMATTER));
      }
   };
}
