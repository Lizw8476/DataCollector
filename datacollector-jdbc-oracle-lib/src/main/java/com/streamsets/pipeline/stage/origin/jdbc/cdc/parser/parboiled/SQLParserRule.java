package com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.parboiled;

public enum SQLParserRule {
   SCHEMA("Schema"),
   TABLE("Table"),
   COLUMN("Column"),
   VALUE("Value"),
   BLOB_CONTENT("BlobContent"),
   CLOB_CONTENT("ClobContent"),
   LOB_LEN("LobLen"),
   LOB_E_LEN("LobELen"),
   LOB_OFFSET("LobOffset");

   public final String rule;

   private SQLParserRule(String rule) {
      this.rule = rule;
   }

   // $FF: synthetic method
   private static SQLParserRule[] $values() {
      return new SQLParserRule[]{SCHEMA, TABLE, COLUMN, VALUE, BLOB_CONTENT, CLOB_CONTENT, LOB_LEN, LOB_E_LEN, LOB_OFFSET};
   }
}
