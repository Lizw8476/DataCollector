package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity;

import java.util.regex.Pattern;

public class TableFilter {
   private final Pattern schemaPattern;
   private final Pattern tablePattern;
   private final Pattern exclusionPattern;

   public TableFilter(Pattern schemaPattern, Pattern tablePattern, Pattern exclusionPattern) {
      this.schemaPattern = schemaPattern;
      this.tablePattern = tablePattern;
      this.exclusionPattern = exclusionPattern;
   }

   public Pattern getSchemaPattern() {
      return this.schemaPattern;
   }

   public Pattern getTablePattern() {
      return this.tablePattern;
   }

   public Pattern getExclusionPattern() {
      return this.exclusionPattern;
   }
}
