package com.streamsets.pipeline.stage.destination.snowflake.definitions;

import com.amazonaws.util.StringUtils;
import com.streamsets.stage.config.definitions.ColumnDef;
import com.streamsets.stage.config.definitions.ColumnType;

public class ColumnDefImpl implements ColumnDef {
   private String name;
   private ColumnType type;
   private String typeAsString;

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

   public ColumnDef setType(ColumnType type) {
      this.type = type;
      return this;
   }

   public String getTypeAsString() {
      return StringUtils.isNullOrEmpty(this.typeAsString) ? this.type.toString() : this.typeAsString;
   }

   public ColumnDef setTypeAsString(String typeAsString) {
      this.typeAsString = typeAsString;
      return this;
   }

   public String getSize() {
      return null;
   }

   public ColumnDef setSize(String size) {
      return null;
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
}
