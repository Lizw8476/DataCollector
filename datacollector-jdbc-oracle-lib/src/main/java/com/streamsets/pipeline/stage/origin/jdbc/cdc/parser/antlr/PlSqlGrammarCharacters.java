package com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.antlr;

import org.antlr.v4.runtime.CharStream;
import org.antlr.v4.runtime.misc.Interval;

public class PlSqlGrammarCharacters implements CharStream {
   public static final String SEMICOLON = ";";
   private final CharStream stream;

   public PlSqlGrammarCharacters(CharStream stream) {
      this.stream = stream;
   }

   public String getText(Interval interval) {
      return this.stream.getText(interval);
   }

   public void consume() {
      this.stream.consume();
   }

   public int LA(int i) {
      int c = this.stream.LA(i);
      return c <= 0 ? c : Character.toUpperCase(c);
   }

   public int mark() {
      return this.stream.mark();
   }

   public void release(int marker) {
      this.stream.release(marker);
   }

   public int index() {
      return this.stream.index();
   }

   public void seek(int index) {
      this.stream.seek(index);
   }

   public int size() {
      return this.stream.size();
   }

   public String getSourceName() {
      return this.stream.getSourceName();
   }

   public static String toOracle(String statement) {
      if (!statement.endsWith(";")) {
         statement = statement + ";";
      }

      return statement;
   }
}
