package com.streamsets.pipeline.stage.destination.definitions;

import com.streamsets.stage.config.definitions.ColumnDef;
import com.streamsets.stage.config.definitions.ColumnType;

public class ColumnDefImpl implements ColumnDef {
   private String name;
   private ColumnType type;
   private String typeAsString;
   private String size;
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
      return this.typeAsString;
   }

   public ColumnDef setTypeAsString(String typeAsString) {
      this.typeAsString = typeAsString;
      return this;
   }

   public String getSize() {
      return this.size;
   }

   public ColumnDef setSize(String size) {
      this.size = size;
      return this;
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
      return String.format("ColumnDef{name='%s', type='%s'}", this.name, this.typeAsString);
   }
}
