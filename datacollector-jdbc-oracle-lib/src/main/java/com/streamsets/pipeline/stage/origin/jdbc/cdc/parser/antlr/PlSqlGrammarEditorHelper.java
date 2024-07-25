package com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.antlr;

import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;

public class PlSqlGrammarEditorHelper {
   public static String extractName(OracleCDCOriginRealm realm, String raw) {
      String name = raw;
      if (raw.startsWith(PlSqlGrammarEditorHelper.Quote.DOUBLE.quote)) {
         name = raw.substring(PlSqlGrammarEditorHelper.Quote.DOUBLE.length, raw.length() - PlSqlGrammarEditorHelper.Quote.DOUBLE.length);
      } else if (!realm.getConfiguration().oracle.caseSensitive) {
         name = raw.toUpperCase();
      }

      return name;
   }

   private static enum Quote {
      DOUBLE("\"", 1),
      SIMPLE("'", 1);

      public final String quote;
      public final int length;

      private Quote(String quote, int length) {
         this.quote = quote;
         this.length = length;
      }

      // $FF: synthetic method
      private static Quote[] $values() {
         return new Quote[]{DOUBLE, SIMPLE};
      }
   }
}
