package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector;

public enum DatabaseLanguage {
   DCL("dcl", "Control", "Data Control Language"),
   DDL("ddl", "Dictionary", "Data Definition Language"),
   DML("dml", "Data", "Data Manipulation Language"),
   TCL("tcl", "Transaction", "Transaction Control Language"),
   DQL("dql", "Query", "Data Query Language"),
   SYS("sys", "System", "System Internal Management");

   private final String name;
   private final String alias;
   private final String description;

   private DatabaseLanguage(String name, String alias, String description) {
      this.name = name;
      this.alias = alias;
      this.description = description;
   }

   public String getName() {
      return this.name;
   }

   public String getAlias() {
      return this.alias;
   }

   public String getDescription() {
      return this.description;
   }

   // $FF: synthetic method
   private static DatabaseLanguage[] $values() {
      return new DatabaseLanguage[]{DCL, DDL, DML, TCL, DQL, SYS};
   }
}
