package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import com.streamsets.pipeline.lib.errordetailsretriever.ErrorLogFormatter;
import com.streamsets.pipeline.lib.jdbc.JdbcErrors;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.PostgresSQLColumnTypes;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.temporal.ChronoField;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PostgresWalRecordTransformer {
   private static final String FORMAT_YYYY_MM_DD = "yyyy-MM-dd";
   private static final String FORMAT_HH_MM_SS = "HH:mm:ss";
   private static final String FORMAT_YYYY_MM_DD_HH_MM_SS = "yyyy-MM-dd HH:mm:ss";
   private static final DateTimeFormatter DATE_FORMATTER;
   private static final DateTimeFormatter DATE_TIME_FORMATTER;
   private static final DateTimeFormatter DATE_TIME_TZ_FORMATTER;
   private static final DateTimeFormatter TIME_FORMATTER;
   private static final DateTimeFormatter TIME_TZ_FORMATTER;
   private static final Logger LOG = LoggerFactory.getLogger(PostgresWalRecordTransformer.class);
   private final ZoneId zoneId;

   public PostgresWalRecordTransformer(ZoneId zoneId) {
      this.zoneId = zoneId;
   }

   public Field transformOperation(Field inputType, Field inputValue) {
      return this.transformField(inputType, inputValue);
   }

   public void transformTransaction(Record recordToTransform) {
      Map valueAsMap = recordToTransform.get().getValueAsMap();
      Field changeField = (Field)valueAsMap.get("change");
      changeField.getValueAsList().forEach((changeSet) -> {
         Map changeMap = changeSet.getValueAsMap();
         Field columnNamesField = (Field)changeMap.get("columnnames");
         List columnNames = columnNamesField == null ? Collections.emptyList() : columnNamesField.getValueAsList();
         Field columnTypesField = (Field)changeMap.get("columntypes");
         List columnTypes = columnTypesField == null ? Collections.emptyList() : columnTypesField.getValueAsList();
         Field columnValuesField = (Field)changeMap.get("columnvalues");
         List columnValues = columnValuesField == null ? Collections.emptyList() : columnValuesField.getValueAsList();

         for(int index = 0; index < columnTypes.size(); ++index) {
            Field fieldType = (Field)columnTypes.get(index);
            Field oldValue = (Field)columnValues.get(index);

            try {
               Field newValue = this.transformField(fieldType, oldValue);
               if (newValue != null) {
                  columnValues.set(index, newValue);
               }
            } catch (Exception var15) {
               String columnName = ((Field)columnNames.get(index)).getValueAsString();
               LOG.error(ErrorLogFormatter.formatException(JdbcErrors.JDBC_03, var15, new Object[]{columnName, fieldType, oldValue.getValueAsString(), var15.getMessage()}));
               throw new OnRecordErrorException(recordToTransform, JdbcErrors.JDBC_03, new Object[]{columnName, fieldType, oldValue.getValueAsString(), var15.getMessage()});
            }
         }

      });
   }

   public static boolean isTransformable(String type) {
      String normal = PostgresSQLColumnTypes.normalizePostgresName(type);
      return normal.equals("date") || normal.equals("time") || normal.equals("time without time zone") || normal.equals("time with time zone") || normal.equals("timetz") || normal.equals("timestamp") || normal.equals("timestamp with time zone") || normal.equals("timestamp without time zone") || normal.equals("timestamptz");
   }

   private Field transformField(Field inputType, Field inputValue) {
      Field outputValue = null;
      switch (PostgresSQLColumnTypes.normalizePostgresName(inputType.getValueAsString())) {
         case "date":
            if (inputValue.getValue() != null) {
               LocalDate convertedDate = LocalDate.parse(inputValue.getValueAsString(), DATE_FORMATTER);
               outputValue = Field.createDate(Date.from(convertedDate.atStartOfDay(this.zoneId).toInstant()));
            } else {
               outputValue = Field.createDate(null);
            }
            break;
         case "time":
         case "time without time zone":
            if (inputValue.getValue() != null) {
               LocalTime convertedTime = LocalTime.parse(inputValue.getValueAsString(), TIME_FORMATTER);
               outputValue = Field.createTime(Date.from(convertedTime.atDate(LocalDate.ofEpochDay(0L)).atZone(this.zoneId).toInstant()));
            } else {
               outputValue = Field.createTime(null);
            }
            break;
         case "time with time zone":
         case "timetz":
            if (inputValue.getValue() != null) {
               OffsetTime convertedTime = OffsetTime.parse(inputValue.getValueAsString(), TIME_TZ_FORMATTER);
               outputValue = Field.createTime(Date.from(convertedTime.atDate(LocalDate.ofEpochDay(0L)).toInstant()));
            } else {
               outputValue = Field.createTime(null);
            }
            break;
         case "timestamp":
         case "timestamp without time zone":
            if (inputValue.getValue() != null) {
               LocalDateTime convertedDate = LocalDateTime.parse(inputValue.getValueAsString(), DATE_TIME_FORMATTER);
               outputValue = Field.createDatetime(Date.from(convertedDate.atZone(this.zoneId).toInstant()));
            } else {
               outputValue = Field.createDatetime(null);
            }
            break;
         case "timestamp with time zone":
         case "timestamptz":
            if (inputValue.getValue() != null) {
               ZonedDateTime convertedDate = ZonedDateTime.parse(inputValue.getValueAsString(), DATE_TIME_TZ_FORMATTER);
               outputValue = Field.createZonedDateTime(convertedDate);
            } else {
               outputValue = Field.createZonedDateTime(null);
            }
      }

      return outputValue;
   }

   static {
      DateTimeFormatterBuilder dateFormatterBuilder = new DateTimeFormatterBuilder();
      DATE_FORMATTER = dateFormatterBuilder.append(DateTimeFormatter.ofPattern("yyyy-MM-dd")).toFormatter();
      DateTimeFormatterBuilder dateTimeFormatterBuilder = new DateTimeFormatterBuilder();
      dateTimeFormatterBuilder.appendPattern("yyyy-MM-dd HH:mm:ss");
      dateTimeFormatterBuilder.appendFraction(ChronoField.MILLI_OF_SECOND, 0, 6, true);
      DATE_TIME_FORMATTER = dateTimeFormatterBuilder.toFormatter();
      DateTimeFormatterBuilder dateTimeTzFormatterBuilder = new DateTimeFormatterBuilder();
      dateTimeTzFormatterBuilder.appendPattern("yyyy-MM-dd HH:mm:ss");
      dateTimeTzFormatterBuilder.appendFraction(ChronoField.MILLI_OF_SECOND, 0, 6, true);
      dateTimeTzFormatterBuilder.appendPattern("x");
      DATE_TIME_TZ_FORMATTER = dateTimeTzFormatterBuilder.toFormatter();
      DateTimeFormatterBuilder timeTzFormatterBuilder = new DateTimeFormatterBuilder();
      timeTzFormatterBuilder.appendPattern("HH:mm:ss");
      timeTzFormatterBuilder.appendFraction(ChronoField.MILLI_OF_SECOND, 0, 6, true);
      timeTzFormatterBuilder.appendPattern("x");
      TIME_TZ_FORMATTER = timeTzFormatterBuilder.toFormatter();
      DateTimeFormatterBuilder timeFormatterBuilder = new DateTimeFormatterBuilder();
      timeFormatterBuilder.appendPattern("HH:mm:ss");
      timeFormatterBuilder.appendFraction(ChronoField.MILLI_OF_SECOND, 0, 6, true);
      TIME_FORMATTER = timeFormatterBuilder.toFormatter();
   }
}
