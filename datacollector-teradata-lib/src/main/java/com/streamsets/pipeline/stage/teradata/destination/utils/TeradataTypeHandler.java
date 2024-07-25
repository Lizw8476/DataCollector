package com.streamsets.pipeline.stage.teradata.destination.utils;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.stage.teradata.destination.definitions.TeradataColumnType;
import com.streamsets.pipeline.stage.teradata.destination.definitions.TeradataStringFieldConverter;
import com.streamsets.stage.config.data.TypeHandler;
import com.streamsets.stage.config.definitions.ColumnDef;
import com.streamsets.stage.config.definitions.ColumnType;
import com.streamsets.stage.config.definitions.StringFieldConverter;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.StringJoiner;

public class TeradataTypeHandler implements TypeHandler {
   private static TeradataTypeHandler instance;

   private TeradataTypeHandler() {
   }

   public static TeradataTypeHandler getInstance() {
      if (instance == null) {
         instance = new TeradataTypeHandler();
      }

      return instance;
   }

   private static Format[] f(Format... format) {
      return format;
   }

   public TYPES of(TeradataColumnType teradataColumnType) {
      return TeradataTypeHandler.TYPES.valueOf(teradataColumnType.name());
   }

   public TYPES of(Field.Type fieldType) {
      TYPES[] var2 = TeradataTypeHandler.TYPES.values();
      int var3 = var2.length;

      for(int var4 = 0; var4 < var3; ++var4) {
         TYPES type = var2[var4];
         if (type.getFieldType() == fieldType) {
            return type;
         }
      }

      return TeradataTypeHandler.TYPES.CV;
   }

   public String getDdlType(TeradataColumnType teradataColumnType) {
      return TeradataTypeHandler.TYPES.valueOf(teradataColumnType.name()).formatDdlType(null);
   }

   public String getDdlType(TeradataColumnType teradataColumnType, String format) {
      return TeradataTypeHandler.TYPES.valueOf(teradataColumnType.name()).getDdlType() + format;
   }

   public String getDdlType(TeradataColumnType teradataColumnType, ResultSet helpTableResultSet) {
      return TeradataTypeHandler.TYPES.valueOf(teradataColumnType.name()).formatDdlType(helpTableResultSet);
   }

   public TeradataColumnType getInferredDbType(Field.Type fieldType) {
      return this.of(fieldType).getColumnType();
   }

   public Field.Type getInferredFieldType(ColumnDef columnDef) {
      return this.of((TeradataColumnType)columnDef.getType()).getFieldType();
   }

   public StringFieldConverter getConverterFor(Field.Type fieldType, ColumnType targetColumnType) {
      TYPES targetColumnTypeDef = this.of((TeradataColumnType)targetColumnType);
      if (fieldType == targetColumnTypeDef.getFieldType()) {
         return targetColumnTypeDef.getConverter();
      } else {
         switch ((TeradataColumnType)targetColumnType) {
            case CF:
            case CV:
            case CO:
               return StringFieldConverter.OBJECT_CONVERTER;
            case D:
            case I8:
            case F:
            case I:
            case N:
            case I1:
            case I2:
               switch (fieldType) {
                  case BOOLEAN:
                  case BYTE:
                  case DECIMAL:
                  case DOUBLE:
                  case FLOAT:
                  case INTEGER:
                  case LONG:
                  case SHORT:
                     return StringFieldConverter.OBJECT_CONVERTER;
                  default:
                     return null;
               }
            case BV:
               switch (fieldType) {
                  case BYTE_ARRAY:
                     return StringFieldConverter.OBJECT_CONVERTER;
                  default:
                     return null;
               }
            default:
               return null;
         }
      }
   }

   private static class Format {
      private final String metadataField;
      private final String formatDefault;

      private Format(String metadataField, String formatDefault) {
         this.metadataField = metadataField;
         this.formatDefault = formatDefault;
      }

      private String getFormat(ResultSet helpTableResultSet) {
         try {
            return helpTableResultSet == null ? this.formatDefault : helpTableResultSet.getString(this.metadataField);
         } catch (SQLException var3) {
            return this.formatDefault;
         }
      }

      // $FF: synthetic method
      Format(String x0, String x1, Object x2) {
         this(x0, x1);
      }
   }

   private static enum TYPES {
      BF(TeradataColumnType.BF, "BYTE", Type.BYTE, StringFieldConverter.OBJECT_CONVERTER, (Format[])null),
      BV(TeradataColumnType.BV, "VARBYTE", Type.BYTE_ARRAY, StringFieldConverter.BYTE_ARRAY_CONVERTER, TeradataTypeHandler.f(new Format("Max Length", "255"))),
      BO(TeradataColumnType.BO, "BLOB", Type.BYTE_ARRAY, StringFieldConverter.BYTE_ARRAY_CONVERTER, TeradataTypeHandler.f(new Format("Max Length", "2097088000"))),
      CF(TeradataColumnType.CF, "CHARACTER", Type.CHAR, StringFieldConverter.OBJECT_CONVERTER, (Format[])null),
      CV(TeradataColumnType.CV, "VARCHAR", Type.STRING, StringFieldConverter.OBJECT_CONVERTER, TeradataTypeHandler.f(new Format("Max Length", "255"))),
      CO(TeradataColumnType.CO, "CLOB", Type.STRING, StringFieldConverter.OBJECT_CONVERTER, TeradataTypeHandler.f(new Format("Max Length", "2097088000"))),
      D(TeradataColumnType.D, "DECIMAL", Type.DECIMAL, StringFieldConverter.OBJECT_CONVERTER, TeradataTypeHandler.f(new Format("Decimal Total Digits", "5"), new Format("Decimal Fractional Digits", "0"))),
      I8(TeradataColumnType.I8, "BIGINT", Type.LONG, StringFieldConverter.OBJECT_CONVERTER, (Format[])null),
      F(TeradataColumnType.F, "FLOAT", Type.FLOAT, StringFieldConverter.OBJECT_CONVERTER, (Format[])null),
      I(TeradataColumnType.I, "INTEGER", Type.INTEGER, StringFieldConverter.OBJECT_CONVERTER, (Format[])null),
      N(TeradataColumnType.N, "NUMBER", Type.INTEGER, StringFieldConverter.OBJECT_CONVERTER, (Format[])null),
      I1(TeradataColumnType.I1, "BYTEINT", Type.INTEGER, StringFieldConverter.OBJECT_CONVERTER, (Format[])null),
      I2(TeradataColumnType.I2, "SMALLINT", Type.SHORT, StringFieldConverter.OBJECT_CONVERTER, (Format[])null),
      AT(TeradataColumnType.AT, "TIME", Type.TIME, StringFieldConverter.TIME_CONVERTER, (Format[])null),
      DA(TeradataColumnType.DA, "DATE", Type.DATE, StringFieldConverter.DATE_CONVERTER, (Format[])null),
      TS(TeradataColumnType.TS, "TIMESTAMP", Type.DATETIME, StringFieldConverter.DATETIME_CONVERTER, (Format[])null),
      SZ(TeradataColumnType.SZ, "TIMESTAMP WITH TIME ZONE", Type.ZONED_DATETIME, TeradataStringFieldConverter.ZONED_DATETIME_CONVERTER, (Format[])null),
      TZ(TeradataColumnType.TZ, "TIME WITH TIME ZONE", Type.TIME, StringFieldConverter.TIME_CONVERTER, (Format[])null),
      SC(TeradataColumnType.SC, "INTERVAL SECOND", Type.STRING, StringFieldConverter.OBJECT_CONVERTER, (Format[])null),
      MS(TeradataColumnType.MS, "INTERVAL MINUTE TO SECOND", Type.STRING, StringFieldConverter.OBJECT_CONVERTER, (Format[])null),
      MI(TeradataColumnType.MI, "INTERVAL MINUTE", Type.STRING, StringFieldConverter.OBJECT_CONVERTER, (Format[])null),
      HR(TeradataColumnType.HR, "INTERVAL HOUR", Type.STRING, StringFieldConverter.OBJECT_CONVERTER, (Format[])null),
      HM(TeradataColumnType.HM, "INTERVAL HOUR TO MINUTE", Type.STRING, StringFieldConverter.OBJECT_CONVERTER, (Format[])null),
      HS(TeradataColumnType.HS, "INTERVAL HOUR TO SECOND", Type.STRING, StringFieldConverter.OBJECT_CONVERTER, (Format[])null),
      DY(TeradataColumnType.DY, "INTERVAL DAY", Type.STRING, StringFieldConverter.OBJECT_CONVERTER, (Format[])null),
      DH(TeradataColumnType.DH, "INTERVAL DAY TO HOUR", Type.STRING, StringFieldConverter.OBJECT_CONVERTER, (Format[])null),
      DM(TeradataColumnType.DM, "INTERVAL DAY TO MINUTE", Type.STRING, StringFieldConverter.OBJECT_CONVERTER, (Format[])null),
      DS(TeradataColumnType.DS, "INTERVAL DAY TO SECOND", Type.STRING, StringFieldConverter.OBJECT_CONVERTER, (Format[])null),
      MO(TeradataColumnType.MO, "INTERVAL MONTH", Type.STRING, StringFieldConverter.OBJECT_CONVERTER, (Format[])null),
      YM(TeradataColumnType.YM, "INTERVAL YEAR TO MONTH", Type.STRING, StringFieldConverter.OBJECT_CONVERTER, (Format[])null),
      YR(TeradataColumnType.YR, "INTERVAL YEAR", Type.STRING, StringFieldConverter.OBJECT_CONVERTER, (Format[])null),
      BOOLEAN(TeradataColumnType.CV, "VARCHAR", Type.BOOLEAN, StringFieldConverter.OBJECT_CONVERTER, (Format[])null),
      DOUBLE(TeradataColumnType.F, "FLOAT", Type.DOUBLE, StringFieldConverter.OBJECT_CONVERTER, (Format[])null),
      FILE_REF(TeradataColumnType.CV, "VARCHAR", Type.FILE_REF, StringFieldConverter.OBJECT_CONVERTER, (Format[])null);

      private final TeradataColumnType columnType;
      private final String ddlType;
      private final Field.Type fieldType;
      private final StringFieldConverter converter;
      private final Format[] format;

      private TYPES(TeradataColumnType columnType, String ddlType, Field.Type fieldType, StringFieldConverter converter, Format[] format) {
         this.columnType = columnType;
         this.ddlType = ddlType;
         this.format = format;
         this.fieldType = fieldType;
         this.converter = converter;
      }

      public String formatDdlType(ResultSet helpTableResultSet) {
         return this.ddlType + this.getFormat(helpTableResultSet);
      }

      public String getFormat(ResultSet helpTableResultSet) {
         String formatDdl = "";
         if (this.format != null) {
            StringJoiner formatJoiner = new StringJoiner(",");
            Format[] var4 = this.format;
            int var5 = var4.length;

            for(int var6 = 0; var6 < var5; ++var6) {
               Format formatPart = var4[var6];
               formatJoiner.add(formatPart.getFormat(helpTableResultSet));
            }

            formatDdl = "(" + formatJoiner + ")";
         }

         return formatDdl;
      }

      public TeradataColumnType getColumnType() {
         return this.columnType;
      }

      public String getDdlType() {
         return this.ddlType;
      }

      public Field.Type getFieldType() {
         return this.fieldType;
      }

      public StringFieldConverter getConverter() {
         return this.converter;
      }

      // $FF: synthetic method
      private static TYPES[] $values() {
         return new TYPES[]{BF, BV, BO, CF, CV, CO, D, I8, F, I, N, I1, I2, AT, DA, TS, SZ, TZ, SC, MS, MI, HR, HM, HS, DY, DH, DM, DS, MO, YM, YR, BOOLEAN, DOUBLE, FILE_REF};
      }
   }
}
