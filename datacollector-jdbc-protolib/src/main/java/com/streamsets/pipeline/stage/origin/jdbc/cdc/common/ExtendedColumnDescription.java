package com.streamsets.pipeline.stage.origin.jdbc.cdc.common;

import java.sql.JDBCType;

public class ExtendedColumnDescription {
   private final int type;
   private final String datatype;
   private final int size;
   private final int precision;
   private final int scale;
   private final boolean signed;
   private final boolean currency;

   public ExtendedColumnDescription(int type, int size, int precision, int scale, boolean signed, boolean currency) {
      this.type = type;

      String _datatype;
      try {
         _datatype = JDBCType.valueOf(type).getName();
      } catch (IllegalArgumentException var9) {
         _datatype = "UNKNOWN";
      }

      this.datatype = _datatype;
      this.size = size;
      this.precision = precision;
      this.scale = scale;
      this.signed = signed;
      this.currency = currency;
   }

   public int getType() {
      return this.type;
   }

   public String getDatatype() {
      return this.datatype;
   }

   public int getSize() {
      return this.size;
   }

   public int getPrecision() {
      return this.precision;
   }

   public int getScale() {
      return this.scale;
   }

   public boolean isSigned() {
      return this.signed;
   }

   public boolean isCurrency() {
      return this.currency;
   }

   public String toString() {
      return "type" + '=' + '\'' + this.getType() + '\'' + ',' + "datatype" + '=' + '\'' + this.getDatatype() + '\'' + ',' + "size" + '=' + '\'' + this.getSize() + '\'' + ',' + "precision" + '=' + '\'' + this.getPrecision() + '\'' + ',' + "scale" + '=' + '\'' + this.getScale() + '\'' + ',' + "signed" + '=' + '\'' + this.isSigned() + '\'' + ',' + "currency" + '=' + '\'' + this.isCurrency() + '\'' + ',';
   }
}
