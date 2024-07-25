package com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.parboiled;

public class SQLParserHelper {
   public static final String REFERENCED_NULL = null;
   public static final String EXPLICIT_NULL = "NULL";
   public static final String IMPLICIT_NULL = "''";
   public static final String EXPLICIT_BLANK = "";
   public static final String ENCODED_NULL = "HEXTORAW('')";

   public static String extractText(String raw) {
      String text = raw;
      Quote[] var2 = SQLParserHelper.Quote.values();
      int var3 = var2.length;

      for(int var4 = 0; var4 < var3; ++var4) {
         Quote quote = var2[var4];
         if (raw.startsWith(quote.quote)) {
            text = raw.substring(quote.length, raw.length() - quote.length);
            break;
         }
      }

      return text;
   }

   public static String formatColumn(String column) {
      return extractText(column);
   }

   public static String formatValue(String value) {
      String text = value != REFERENCED_NULL && !value.equalsIgnoreCase("NULL") ? (!value.equalsIgnoreCase("''") && !value.equalsIgnoreCase("HEXTORAW('')") ? (value.startsWith(SQLParserHelper.Quote.SINGLE_SIMPLE.quote) && value.endsWith(SQLParserHelper.Quote.SINGLE_SIMPLE.quote) ? extractText(value).replaceAll(SQLParserHelper.Quote.DOUBLE_SIMPLE.quote, SQLParserHelper.Quote.SINGLE_SIMPLE.quote) : extractText(value)) : "''") : REFERENCED_NULL;
      return text;
   }

   private static enum Quote {
      DOUBLE_AND_SIMPLE("\"'", 2),
      SINGLE_DOUBLE("\"", 1),
      SINGLE_SIMPLE("'", 1),
      DOUBLE_SIMPLE("''", 2);

      public final String quote;
      public final int length;

      private Quote(String quote, int length) {
         this.quote = quote;
         this.length = length;
      }

      // $FF: synthetic method
      private static Quote[] $values() {
         return new Quote[]{DOUBLE_AND_SIMPLE, SINGLE_DOUBLE, SINGLE_SIMPLE, DOUBLE_SIMPLE};
      }
   }
}
