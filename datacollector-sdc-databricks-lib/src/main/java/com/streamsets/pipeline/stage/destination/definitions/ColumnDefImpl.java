package com.streamsets.pipeline.stage.destination.definitions;

import com.streamsets.stage.config.definitions.ColumnDef;
import com.streamsets.stage.config.definitions.ColumnType;
import org.apache.commons.lang3.StringUtils;

public class ColumnDefImpl implements ColumnDef {
   private String name;
   private ColumnType type;
   private String typeAsString;
   private static final int HASH_CONSTANT = 31;

   public ColumnDefImpl(String name, ColumnType type, String typeAsString) {
      this.name = name;
      this.type = type;
      this.typeAsString = typeAsString;
   }

   public ColumnDefImpl(String name, ColumnType type) {
      this.name = name;
      this.type = type;
   }

   public ColumnDefImpl() {
   }

   public String getName() {
      return this.name;
   }

   public ColumnDefImpl setName(String name) {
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
      return StringUtils.isEmpty(this.typeAsString) ? this.type.toString() : this.typeAsString;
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
         if (!this.getName().equalsIgnoreCase(columnDef.getName())) {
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
      return String.format("ColumnDef{name='%s', type='%s'", this.name, this.type.toString());
   }
}
