package com.streamsets.pipeline.stage.origin.mysql.schema;

import java.io.Serializable;

public class ColumnValue {
   private final Column header;
   private final Serializable value;

   public ColumnValue(Column header, Serializable value) {
      this.header = header;
      this.value = value;
   }

   public Column getHeader() {
      return this.header;
   }

   public Serializable getValue() {
      return this.value;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder("ColumnValue{");
      sb.append("header=").append(this.header);
      sb.append(", value=").append(this.value);
      sb.append('}');
      return sb.toString();
   }

   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else if (!(o instanceof ColumnValue)) {
         return false;
      } else {
         ColumnValue that = (ColumnValue)o;
         if (this.header != null) {
            if (this.header.equals(that.header)) {
               return this.value != null ? this.value.equals(that.value) : that.value == null;
            }
         } else if (that.header == null) {
            return this.value != null ? this.value.equals(that.value) : that.value == null;
         }

         return false;
      }
   }

   public int hashCode() {
      int result = this.header != null ? this.header.hashCode() : 0;
      result = 31 * result + (this.value != null ? this.value.hashCode() : 0);
      return result;
   }
}
