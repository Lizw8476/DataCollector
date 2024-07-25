package com.streamsets.pipeline.stage.origin.mysql.schema;

public class Column {
   private final String name;
   private final MysqlType type;
   private Boolean isPrimaryKey;

   public Column(String name, MysqlType type) {
      this(name, type, false);
   }

   public Column(String name, MysqlType type, Boolean isPrimaryKey) {
      this.isPrimaryKey = false;
      this.name = name;
      this.type = type;
      this.isPrimaryKey = isPrimaryKey;
   }

   public String getName() {
      return this.name;
   }

   public MysqlType getType() {
      return this.type;
   }

   public Boolean isPrimaryKey() {
      return this.isPrimaryKey;
   }

   public void setIsPrimaryKey(Boolean isPrimaryKey) {
      this.isPrimaryKey = isPrimaryKey;
   }

   public String toString() {
      StringBuilder sb = new StringBuilder("Column{");
      sb.append("name='").append(this.name).append('\'');
      sb.append(", type=").append(this.type);
      sb.append(", isPrimaryKey=").append(this.isPrimaryKey);
      sb.append('}');
      return sb.toString();
   }

   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else if (!(o instanceof Column)) {
         return false;
      } else {
         Column column = (Column)o;
         if (this.name != null) {
            if (this.name.equals(column.name)) {
               return this.type == column.type;
            }
         } else if (column.name == null) {
            return this.type == column.type;
         }

         return false;
      }
   }

   public int hashCode() {
      int result = this.name != null ? this.name.hashCode() : 0;
      result = 31 * result + (this.type != null ? this.type.hashCode() : 0);
      return result;
   }
}
