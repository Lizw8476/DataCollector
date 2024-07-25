package com.streamsets.pipeline.lib.jdbc;

public enum JdbcDatabaseMetaDataColumnIsAutoIncrementValue {
   YES("YES"),
   NO("NO"),
   EMPTY("");

   private final String value;

   private JdbcDatabaseMetaDataColumnIsAutoIncrementValue(String value) {
      this.value = value;
   }

   public String getValue() {
      return this.value;
   }

   // $FF: synthetic method
   private static JdbcDatabaseMetaDataColumnIsAutoIncrementValue[] $values() {
      return new JdbcDatabaseMetaDataColumnIsAutoIncrementValue[]{YES, NO, EMPTY};
   }
}
