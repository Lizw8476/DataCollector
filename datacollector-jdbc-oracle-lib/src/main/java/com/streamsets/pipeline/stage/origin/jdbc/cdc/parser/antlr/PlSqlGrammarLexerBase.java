package com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.antlr;

import org.antlr.v4.runtime.CharStream;
import org.antlr.v4.runtime.Lexer;

public abstract class PlSqlGrammarLexerBase extends Lexer {
   public PlSqlGrammarLexerBase self = this;

   public PlSqlGrammarLexerBase(CharStream input) {
      super(input);
   }

   public boolean IsNewlineAtPos(int pos) {
      int la = this._input.LA(pos);
      return la == -1 || la == 10;
   }
}
