package com.streamsets.pipeline.stage.origin.jdbc.table;

import com.streamsets.pipeline.api.Label;

public enum QuoteChar implements Label {
   NONE("NONE", ""),
   BACKTICK("BACKTICK", "`"),
   DOUBLE_QUOTES("DOUBLE QUOTES", "\""),
   SQUARE_BRACKETS("SQUARE BRACKETS", "[");

   private final String label;
   private final String quoteCharacter;

   private QuoteChar(String label, String quoteCharacter) {
      this.label = label;
      this.quoteCharacter = quoteCharacter;
   }

   public String getLabel() {
      return this.label;
   }

   public String getQuoteCharacter() {
      return this.quoteCharacter;
   }

   // $FF: synthetic method
   private static QuoteChar[] $values() {
      return new QuoteChar[]{NONE, BACKTICK, DOUBLE_QUOTES, SQUARE_BRACKETS};
   }
}
