package com.streamsets.stage.config.definitions;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ext.ContextExtensions;
import com.streamsets.pipeline.api.ext.JsonRecordWriter;
import com.streamsets.pipeline.api.ext.io.OverrunReader;
import com.streamsets.pipeline.api.ext.json.Mode;
import com.streamsets.pipeline.lib.parser.json.JsonCharDataParser;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Date;
import org.apache.commons.codec.DecoderException;
import org.apache.commons.codec.binary.Hex;

public interface StringFieldConverter {
   ZoneId UTC = ZoneId.of("UTC");
   StringFieldConverter OBJECT_CONVERTER = new StringFieldConverter() {
      public Field toStringField(Stage.Context context, Field field) {
         return Field.create(field.getValueAsString());
      }

      public Field fromStringField(Stage.Context context, String field, Field.Type type) {
         return Field.create(type, field);
      }
   };
   DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
   StringFieldConverter DATE_CONVERTER = new StringFieldConverter() {
      public Field toStringField(Stage.Context context, Field field) {
         LocalDateTime localDateTime = field.getValueAsDate().toInstant().atZone(UTC).toLocalDateTime();
         return Field.create(localDateTime.format(DATE_FORMATTER));
      }

      public Field fromStringField(Stage.Context context, String field, Field.Type type) {
         Date date = field == null ? null : Date.from(LocalDate.parse(field, DATE_FORMATTER).atStartOfDay(UTC).toInstant());
         return Field.createDate(date);
      }
   };
   DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
   StringFieldConverter DATETIME_CONVERTER = new StringFieldConverter() {
      public Field toStringField(Stage.Context context, Field field) {
         LocalDateTime localDateTime = field.getValueAsDate().toInstant().atZone(UTC).toLocalDateTime();
         return Field.create(localDateTime.format(DATETIME_FORMATTER));
      }

      public Field fromStringField(Stage.Context context, String field, Field.Type type) {
         Date date = field == null ? null : Date.from(LocalDateTime.parse(field, DATETIME_FORMATTER).atZone(UTC).toInstant());
         return Field.createDatetime(date);
      }
   };
   DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");
   StringFieldConverter TIME_CONVERTER = new StringFieldConverter() {
      public Field toStringField(Stage.Context context, Field field) {
         LocalDateTime localDateTime = field.getValueAsDate().toInstant().atZone(UTC).toLocalDateTime();
         return Field.create(localDateTime.format(TIME_FORMATTER));
      }

      public Field fromStringField(Stage.Context context, String field, Field.Type type) {
         Date date = field == null ? null : Date.from(LocalTime.from(TIME_FORMATTER.parse(field)).atDate(LocalDate.ofEpochDay(0L)).atZone(UTC).toInstant());
         return Field.createTime(date);
      }
   };
   DateTimeFormatter ZONED_DATETIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS Z");
   StringFieldConverter ZONED_DATETIME_CONVERTER = new StringFieldConverter() {
      public Field toStringField(Stage.Context context, Field field) {
         return Field.create(ZONED_DATETIME_FORMATTER.format(field.getValueAsZonedDateTime()));
      }

      public Field fromStringField(Stage.Context context, String field, Field.Type type) {
         return Field.createZonedDateTime(field == null ? null : ZonedDateTime.parse(field, ZONED_DATETIME_FORMATTER));
      }
   };
   StringFieldConverter HEX_CONVERTER = new StringFieldConverter() {
      public Field toStringField(Stage.Context context, Field field) {
         return Field.create(Hex.encodeHexString(field.getValueAsByteArray()));
      }

      public Field fromStringField(Stage.Context context, String field, Field.Type type) {
         byte[] decoded = null;
         if (field != null) {
            try {
               decoded = Hex.decodeHex(field.toCharArray());
            } catch (DecoderException var6) {
               throw new RuntimeException("Should not happen: " + var6, var6);
            }
         }

         return Field.create(decoded);
      }
   };
   StringFieldConverter JSON_CONVERTER = new StringFieldConverter() {
      public Field toStringField(Stage.Context context, Field field) {
         ContextExtensions ext = (ContextExtensions)context;
         StringWriter writer = new StringWriter();

         try {
            Record record = context.createRecord("id");
            record.set(field);
            JsonRecordWriter recordWriter = ext.createJsonRecordWriter(writer, Mode.MULTIPLE_OBJECTS);
            recordWriter.write(record);
            recordWriter.close();
         } catch (IOException var7) {
            throw new RuntimeException("Should not happen: " + var7, var7);
         }

         return Field.create(writer.toString());
      }

      public Field fromStringField(Stage.Context context, String field, Field.Type type) {
         Field resultingField;
         if (field == null) {
            resultingField = Field.create(type, null);
         } else {
            try {
               OverrunReader reader = new OverrunReader(new StringReader(field), -1, false, true);

               try {
                  JsonCharDataParser parser = new JsonCharDataParser(context, "", reader, 0L, Mode.MULTIPLE_OBJECTS, -1);
                  resultingField = parser.parseAsField();
               } catch (Throwable var9) {
                  try {
                     reader.close();
                  } catch (Throwable var8) {
                     var9.addSuppressed(var8);
                  }

                  throw var9;
               }

               reader.close();
            } catch (IOException var10) {
               throw new RuntimeException("Should not happen: " + var10, var10);
            }
         }

         return resultingField;
      }
   };
   StringFieldConverter BYTE_ARRAY_CONVERTER = new StringFieldConverter() {
      public Field toStringField(Stage.Context context, Field field) {
         return Field.create(Base64.getEncoder().encodeToString(field.getValueAsByteArray()));
      }

      public Field fromStringField(Stage.Context context, String field, Field.Type type) {
         return Field.create(field == null ? null : Base64.getDecoder().decode(field));
      }
   };

   Field toStringField(Stage.Context var1, Field var2);

   Field fromStringField(Stage.Context var1, String var2, Field.Type var3);

   static StringFieldConverter getNewLineReplacerConverter(final String newLineReplacement) {
      return new StringFieldConverter() {
         public Field toStringField(Stage.Context context, Field field) {
            return Field.create(field.getValueAsString().replace("\r\n", newLineReplacement).replace("\r", newLineReplacement).replace("\n", newLineReplacement));
         }

         public Field fromStringField(Stage.Context context, String field, Field.Type type) {
            return Field.create(field == null ? null : field.replace("\r\n", newLineReplacement).replace("\r", newLineReplacement).replace("\n", newLineReplacement));
         }
      };
   }
}
