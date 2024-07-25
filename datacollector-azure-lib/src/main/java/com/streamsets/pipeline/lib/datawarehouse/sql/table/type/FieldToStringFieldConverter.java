package com.streamsets.pipeline.lib.datawarehouse.sql.table.type;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ext.ContextExtensions;
import com.streamsets.pipeline.api.ext.JsonRecordWriter;
import com.streamsets.pipeline.api.ext.json.Mode;
import java.io.IOException;
import java.io.StringWriter;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.TimeZone;
import org.apache.commons.codec.binary.Hex;

public interface FieldToStringFieldConverter {
   TimeZone UTC = TimeZone.getTimeZone("UTC");
   FieldToStringFieldConverter OBJECT_CONVERTER = (c, f) -> {
      return Field.create(f.getValueAsString());
   };
   FieldToStringFieldConverter DATE_CONVERTER = (c, f) -> {
      DateTimeFormatter dtf = (DateTimeFormatter)c.getStageRunnerSharedMap().computeIfAbsent("DATE_CONVERTER", (k) -> {
         return DateTimeFormatter.ofPattern("yyyy-MM-dd");
      });
      LocalDateTime localDateTime = f.getValueAsDate().toInstant().atZone(ZoneId.of("UTC")).toLocalDateTime();
      return Field.create(localDateTime.format(dtf));
   };
   FieldToStringFieldConverter DATETIME_CONVERTER = (c, f) -> {
      DateTimeFormatter dtf = (DateTimeFormatter)c.getStageRunnerSharedMap().computeIfAbsent("DATETIME_CONVERTER", (k) -> {
         return DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
      });
      LocalDateTime localDateTime = f.getValueAsDate().toInstant().atZone(ZoneId.of("UTC")).toLocalDateTime();
      return Field.create(localDateTime.format(dtf));
   };
   FieldToStringFieldConverter TIME_CONVERTER = (c, f) -> {
      DateTimeFormatter dtf = (DateTimeFormatter)c.getStageRunnerSharedMap().computeIfAbsent("TIME_CONVERTER", (k) -> {
         return DateTimeFormatter.ofPattern("HH:mm:ss.SSS");
      });
      LocalDateTime localDateTime = f.getValueAsDate().toInstant().atZone(ZoneId.of("UTC")).toLocalDateTime();
      return Field.create(localDateTime.format(dtf));
   };
   FieldToStringFieldConverter ZONED_DATETIME_CONVERTER = (c, f) -> {
      DateTimeFormatter dtf = (DateTimeFormatter)c.getStageRunnerSharedMap().computeIfAbsent("ZONED_DATETIME_CONVERTER", (k) -> {
         return DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS Z");
      });
      return Field.create(dtf.format(f.getValueAsZonedDateTime()));
   };
   FieldToStringFieldConverter HEX_CONVERTER = (c, f) -> {
      return Field.create(Hex.encodeHexString(f.getValueAsByteArray()));
   };
   FieldToStringFieldConverter TO_JSON_CONVERTER = (c, f) -> {
      ContextExtensions ext = (ContextExtensions)c;
      StringWriter writer = new StringWriter();

      try {
         Record record = c.createRecord("id");
         record.set(f);
         JsonRecordWriter recordWriter = ext.createJsonRecordWriter(writer, Mode.MULTIPLE_OBJECTS);
         recordWriter.write(record);
         recordWriter.close();
      } catch (IOException var6) {
         throw new RuntimeException("Should not happen: " + var6, var6);
      }

      return Field.create(writer.toString());
   };
   FieldToStringFieldConverter BOOLEAN_CONVERTER = (c, f) -> {
      return Field.create(f.getValueAsBoolean() ? 1 : 0);
   };

   Field toStringField(Stage.Context var1, Field var2);
}
