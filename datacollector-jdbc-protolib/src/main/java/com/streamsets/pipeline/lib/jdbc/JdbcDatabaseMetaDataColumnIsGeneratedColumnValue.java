package com.streamsets.pipeline.lib.jdbc;

public enum JdbcDatabaseMetaDataColumnIsGeneratedColumnValue {
   YES("YES"),
   NO("NO"),
   EMPTY("");

   private final String value;

   private JdbcDatabaseMetaDataColumnIsGeneratedColumnValue(String value) {
      this.value = value;
   }

   public String getValue() {
      return this.value;
   }

   // $FF: synthetic method
   private static JdbcDatabaseMetaDataColumnIsGeneratedColumnValue[] $values() {
      return new JdbcDatabaseMetaDataColumnIsGeneratedColumnValue[]{YES, NO, EMPTY};
   }
}
