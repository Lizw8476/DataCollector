package com.streamsets.pipeline.lib.jdbc;

import com.streamsets.pipeline.api.Label;

public enum JdbcDatabaseMetaDataImportedKey implements Label {
   PKTABLE_CAT("PKTABLE_CAT"),
   PKTABLE_SCHEM("PKTABLE_SCHEM"),
   PKTABLE_NAME("PKTABLE_NAME"),
   PKCOLUMN_NAME("PKCOLUMN_NAME"),
   FKTABLE_CAT("FKTABLE_CAT"),
   FKTABLE_SCHEM("FKTABLE_SCHEM"),
   FKTABLE_NAME("FKTABLE_NAME"),
   FKCOLUMN_NAME("FKCOLUMN_NAME"),
   KEY_SEQ("KEY_SEQ"),
   UPDATE_RULE("UPDATE_RULE"),
   DELETE_RULE("DELETE_RULE"),
   FK_NAME("FK_NAME"),
   PK_NAME("PK_NAME"),
   DEFERRABILITY("DEFERRABILITY");

   private final String label;

   private JdbcDatabaseMetaDataImportedKey(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static JdbcDatabaseMetaDataImportedKey[] $values() {
      return new JdbcDatabaseMetaDataImportedKey[]{PKTABLE_CAT, PKTABLE_SCHEM, PKTABLE_NAME, PKCOLUMN_NAME, FKTABLE_CAT, FKTABLE_SCHEM, FKTABLE_NAME, FKCOLUMN_NAME, KEY_SEQ, UPDATE_RULE, DELETE_RULE, FK_NAME, PK_NAME, DEFERRABILITY};
   }
}
