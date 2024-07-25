package com.streamsets.pipeline.lib.jdbc;

public enum JdbcDatabaseMetaDataImportedKeyDeferrability {
   IMPORTED_KEY_INITIALLY_DEFERRED,
   IMPORTED_KEY_INITIALLY_IMMEDIATE,
   IMPORTED_KEY_NOT_DEFERRABLE;

   // $FF: synthetic method
   private static JdbcDatabaseMetaDataImportedKeyDeferrability[] $values() {
      return new JdbcDatabaseMetaDataImportedKeyDeferrability[]{IMPORTED_KEY_INITIALLY_DEFERRED, IMPORTED_KEY_INITIALLY_IMMEDIATE, IMPORTED_KEY_NOT_DEFERRABLE};
   }
}
