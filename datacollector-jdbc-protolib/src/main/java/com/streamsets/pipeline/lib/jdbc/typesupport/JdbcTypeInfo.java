package com.streamsets.pipeline.lib.jdbc.typesupport;

import com.streamsets.pipeline.lib.jdbc.schemawriter.JdbcSchemaWriter;

public class JdbcTypeInfo {
   JdbcType jdbcType;
   JdbcSchemaWriter schemaWriter;

   JdbcTypeInfo(JdbcType hiveType, JdbcSchemaWriter schemaWriter) {
      this.jdbcType = hiveType;
      this.schemaWriter = schemaWriter;
   }

   public JdbcType getJdbcType() {
      return this.jdbcType;
   }

   public JdbcSchemaWriter getSchemaWriter() {
      return this.schemaWriter;
   }

   public boolean equals(Object o) {
      if (this == o) {
         return true;
      } else if (o != null && this.getClass() == o.getClass()) {
         JdbcTypeInfo that = (JdbcTypeInfo)o;
         return this.jdbcType == that.jdbcType;
      } else {
         return false;
      }
   }

   public int hashCode() {
      return this.jdbcType.hashCode();
   }

   public String toString() {
      return this.schemaWriter.getColumnTypeName(this.jdbcType);
   }
}
