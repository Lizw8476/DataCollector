package com.streamsets.pipeline.stage.origin.jdbc;

import java.util.Objects;

public class DatabaseTable {
   public static final String LEFT_SQUARED_BRACKET_QUOTING_CHARACTER = "[";
   public static final String RIGHT_SQUARED_BRACKET_QUOTING_CHARACTER = "]";
   public static final String BACKTICK_QUOTING_CHARACTER = "`";
   private final String schema;
   private final String table;
   private final String quotingCharacter;

   public DatabaseTable(String schema, String table) {
      this(schema, table, "");
   }

   public DatabaseTable(String schema, String table, String quotingCharacter) {
      this.schema = schema;
      this.table = table;
      this.quotingCharacter = quotingCharacter;
   }

   public String getSchema() {
      return this.schema;
   }

   public String getTable() {
      return this.table;
   }

   public String getLeftQuotingCharacter() {
      return this.quotingCharacter;
   }

   public String getRightQuotingCharacter() {
      return this.quotingCharacter.equals("[") ? "]" : this.quotingCharacter;
   }

   public String getSchemaTableString() {
      return this.getLeftQuotingCharacter() + (this.getSchema() != null ? this.getSchema() + '.' : "") + this.getTable() + this.getRightQuotingCharacter();
   }

   public boolean equals(Object other) {
      if (this == other) {
         return true;
      } else if (other != null && this.getClass() == other.getClass()) {
         DatabaseTable that = (DatabaseTable)other;
         return Objects.equals(this.getSchema(), that.getSchema()) && Objects.equals(this.getTable(), that.getTable());
      } else {
         return false;
      }
   }

   public int hashCode() {
      return Objects.hash(new Object[]{this.getSchema(), this.getTable()});
   }

   public String toString() {
      return "schema" + '=' + '\'' + this.getSchema() + '\'' + ',' + "table" + '=' + '\'' + this.getTable() + '\'';
   }
}
