package com.streamsets.pipeline.lib.jdbc;

public enum JdbcDatabaseMetaDataColumnNullableValue {
   COLUMN_NO_NULLS,
   COLUMN_NULLABLE,
   COLUMN_NULLABLE_UNKNOWN;

   // $FF: synthetic method
   private static JdbcDatabaseMetaDataColumnNullableValue[] $values() {
      return new JdbcDatabaseMetaDataColumnNullableValue[]{COLUMN_NO_NULLS, COLUMN_NULLABLE, COLUMN_NULLABLE_UNKNOWN};
   }
}
