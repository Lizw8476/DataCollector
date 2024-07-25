package com.streamsets.pipeline.lib.jdbc;

public enum JdbcDatabaseMetaDataColumnIsNullableValue {
   YES("YES"),
   NO("NO"),
   EMPTY("");

   private final String value;

   private JdbcDatabaseMetaDataColumnIsNullableValue(String value) {
      this.value = value;
   }

   public String getValue() {
      return this.value;
   }

   // $FF: synthetic method
   private static JdbcDatabaseMetaDataColumnIsNullableValue[] $values() {
      return new JdbcDatabaseMetaDataColumnIsNullableValue[]{YES, NO, EMPTY};
   }
}
