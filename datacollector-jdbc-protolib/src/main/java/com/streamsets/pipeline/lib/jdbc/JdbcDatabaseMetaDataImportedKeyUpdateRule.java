package com.streamsets.pipeline.lib.jdbc;

public enum JdbcDatabaseMetaDataImportedKeyUpdateRule {
   IMPORTED_NO_ACTION,
   IMPORTED_KEY_CASCADE,
   IMPORTED_KEY_SET_NULL,
   IMPORTED_KEY_SET_DEFAULT,
   IMPORTED_KEY_RESTRICT;

   // $FF: synthetic method
   private static JdbcDatabaseMetaDataImportedKeyUpdateRule[] $values() {
      return new JdbcDatabaseMetaDataImportedKeyUpdateRule[]{IMPORTED_NO_ACTION, IMPORTED_KEY_CASCADE, IMPORTED_KEY_SET_NULL, IMPORTED_KEY_SET_DEFAULT, IMPORTED_KEY_RESTRICT};
   }
}
