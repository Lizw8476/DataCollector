package com.streamsets.pipeline.lib.datawarehouse.sql.table;

import com.streamsets.pipeline.lib.datawarehouse.sql.SqlSchemaUtils;
import com.streamsets.pipeline.lib.datawarehouse.sql.table.type.ColumnType;
import com.streamsets.pipeline.lib.datawarehouse.utils.AzureDataWarehouseUtils;
import com.streamsets.pipeline.stage.conf.datawarehouse.DataConfigs;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ColumnDef {
   private boolean maxSize = false;
   private int decimalNumericPrecision = 38;
   private int decimalNumericScale = 0;
   private static int binarySize;
   private static int varBinarySize;
   private static int ncharSize;
   private static int varcharSize;
   private static int nvarcharSize;
   private static int floatSize;
   private static int datetimeoffsetDatetime2TimeSize = 7;
   private String name;
   private ColumnType type;
   private boolean isDistributionColumn;
   private String collationName = "";
   private Nullability nullability;

   public ColumnDef() {
      this.nullability = Nullability.NULL;
   }

   public static void initializeDataTypes(DataConfigs dataConfigs) {
      binarySize = dataConfigs.binarySize;
      varBinarySize = dataConfigs.varBinarySize;
      ncharSize = dataConfigs.ncharSize;
      varcharSize = dataConfigs.varcharSize;
      nvarcharSize = dataConfigs.nvarcharSize;
      floatSize = dataConfigs.floatSize;
   }

   public String getName() {
      return this.name;
   }

   public ColumnDef setName(String name) {
      this.name = name;
      return this;
   }

   public ColumnType getType() {
      return this.type;
   }

   public ColumnDef setDecimalNumericPrecision(int decimalNumericPrecision, int decimalNumericScale) {
      this.decimalNumericPrecision = decimalNumericPrecision;
      this.decimalNumericScale = decimalNumericScale;
      return this;
   }

   public ColumnDef setIsDistributionColumn(boolean isDistributionColumn) {
      this.isDistributionColumn = isDistributionColumn;
      return this;
   }

   public boolean isDistributionColumn() {
      return this.isDistributionColumn;
   }

   public String getColumnForQuery() {
      String columnStringForQuery = null;
      switch (this.type) {
         case DECIMAL:
         case NUMERIC:
            columnStringForQuery = this.getQueryString("%s %s(%d, %d) %s %s", new Object[]{this.decimalNumericPrecision, this.decimalNumericScale});
            break;
         case CHAR:
         case BINARY:
            columnStringForQuery = this.getQueryString("%s %s(%d) %s %s", new Object[]{binarySize});
            break;
         case VARCHAR:
            if (this.maxSize) {
               columnStringForQuery = this.getQueryString("%s %s(max) %s %s", (Object[])null);
            } else {
               columnStringForQuery = this.getQueryString("%s %s(%d) %s %s", new Object[]{varcharSize});
            }
            break;
         case VARBINARY:
            if (this.maxSize) {
               columnStringForQuery = this.getQueryString("%s %s(max) %s %s", (Object[])null);
            } else {
               columnStringForQuery = this.getQueryString("%s %s(%d) %s %s", new Object[]{varBinarySize});
            }
            break;
         case NCHAR:
            columnStringForQuery = this.getQueryString("%s %s(%d) %s %s", new Object[]{ncharSize});
            break;
         case NVARCHAR:
            if (this.maxSize) {
               columnStringForQuery = this.getQueryString("%s %s(max) %s %s", (Object[])null);
            } else {
               columnStringForQuery = this.getQueryString("%s %s(%d) %s %s", new Object[]{nvarcharSize});
            }
            break;
         case FLOAT:
            columnStringForQuery = this.getQueryString("%s %s(%d) %s %s", new Object[]{floatSize});
            break;
         case DATETIMEOFFSET:
         case DATETIME2:
         case TIME:
            columnStringForQuery = this.getQueryString("%s %s(%d) %s %s", new Object[]{datetimeoffsetDatetime2TimeSize});
            break;
         default:
            columnStringForQuery = this.getQueryString("%s %s %s %s", (Object[])null);
      }

      return columnStringForQuery;
   }

   public ColumnDef setType(ColumnType type) {
      this.type = type;
      return this;
   }

   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else if (o != null && this.getClass() == o.getClass()) {
         ColumnDef columnDef = (ColumnDef)o;
         if (!this.getName().equals(columnDef.getName())) {
            return false;
         } else {
            return this.getType() == columnDef.getType();
         }
      } else {
         return false;
      }
   }

   public int hashCode() {
      int result = this.getName().hashCode();
      result = 31 * result + this.getType().hashCode();
      return result;
   }

   public String toString() {
      return "ColumnDef{name='" + this.name + '\'' + ", type=" + this.type + '}';
   }

   private String getQueryString(String template, Object[] additionalArgs) {
      List objectsList = new ArrayList();
      objectsList.add(SqlSchemaUtils.getQuotedEntityName(this.name));
      objectsList.add(this.type.name());
      if (additionalArgs != null && additionalArgs.length != 0) {
         objectsList.addAll(Arrays.asList(additionalArgs));
      }

      objectsList.add(AzureDataWarehouseUtils.getOrDefault(this.collationName));
      objectsList.add(this.nullability.getStringForQuery());
      return String.format(template, objectsList.toArray());
   }
}
