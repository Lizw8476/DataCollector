package com.streamsets.pipeline.lib.jdbc;

public enum JdbcDatabaseMetaDataImportedKeyDeleteRule {
   IMPORTED_NO_ACTION,
   IMPORTED_KEY_CASCADE,
   IMPORTED_KEY_SET_NULL,
   IMPORTED_KEY_RESTRICT,
   IMPORTED_KEY_SET_DEFAULT;

   // $FF: synthetic method
   private static JdbcDatabaseMetaDataImportedKeyDeleteRule[] $values() {
      return new JdbcDatabaseMetaDataImportedKeyDeleteRule[]{IMPORTED_NO_ACTION, IMPORTED_KEY_CASCADE, IMPORTED_KEY_SET_NULL, IMPORTED_KEY_RESTRICT, IMPORTED_KEY_SET_DEFAULT};
   }
}
