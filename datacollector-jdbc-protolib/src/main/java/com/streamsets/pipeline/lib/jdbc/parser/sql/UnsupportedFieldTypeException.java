package com.streamsets.pipeline.lib.jdbc.parser.sql;

public class UnsupportedFieldTypeException extends RuntimeException {
   public final String column;
   public final String columnVal;
   public final int fieldType;

   UnsupportedFieldTypeException(String column, String columnVal, int fieldType) {
      this.column = column;
      this.columnVal = columnVal;
      this.fieldType = fieldType;
   }
}
