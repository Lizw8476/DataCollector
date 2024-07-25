package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;
import org.apache.commons.csv.CSVFormat;

@GenerateResourceBundle
public enum CsvMode implements Label {
   CSV("Default CSV (ignores empty lines)", CSVFormat.DEFAULT),
   CARET_CSV("Default CSV (Using Caret '^' as delimiter)", CSVFormat.DEFAULT.withDelimiter('^')),
   RFC4180("RFC4180 CSV", CSVFormat.RFC4180),
   EXCEL("MS Excel CSV", CSVFormat.EXCEL),
   MYSQL("MySQL CSV", CSVFormat.MYSQL),
   TDF("Tab Separated Values", CSVFormat.TDF),
   POSTGRES_CSV("PostgreSQL CSV", CSVFormat.POSTGRESQL_CSV),
   POSTGRES_TEXT("PostgreSQL Text", CSVFormat.POSTGRESQL_TEXT),
   CUSTOM("Custom", null),
   MULTI_CHARACTER("Multi Character Delimited", null);

   private final String label;
   private final CSVFormat format;

   private CsvMode(String label, CSVFormat format) {
      this.label = label;
      this.format = format;
   }

   public String getLabel() {
      return this.label;
   }

   public CSVFormat getFormat() {
      return this.format;
   }

   // $FF: synthetic method
   private static CsvMode[] $values() {
      return new CsvMode[]{CSV, CARET_CSV, RFC4180, EXCEL, MYSQL, TDF, POSTGRES_CSV, POSTGRES_TEXT, CUSTOM, MULTI_CHARACTER};
   }
}
