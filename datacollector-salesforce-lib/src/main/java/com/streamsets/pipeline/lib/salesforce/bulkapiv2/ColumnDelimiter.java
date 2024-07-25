package com.streamsets.pipeline.lib.salesforce.bulkapiv2;

public enum ColumnDelimiter {
   BACKQUOTE,
   CARET,
   COMMA,
   PIPE,
   SEMICOLON,
   TAB;

   // $FF: synthetic method
   private static ColumnDelimiter[] $values() {
      return new ColumnDelimiter[]{BACKQUOTE, CARET, COMMA, PIPE, SEMICOLON, TAB};
   }
}
