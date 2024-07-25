package com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.antlr;

import org.antlr.v4.runtime.Parser;
import org.antlr.v4.runtime.TokenStream;

public abstract class PlSqlGrammarParserBase extends Parser {
   private boolean _isVersion12 = true;
   private boolean _isVersion10 = true;
   public PlSqlGrammarParserBase self = this;

   public PlSqlGrammarParserBase(TokenStream input) {
      super(input);
   }

   public boolean isVersion12() {
      return this._isVersion12;
   }

   public void setVersion12(boolean value) {
      this._isVersion12 = value;
   }

   public boolean isVersion10() {
      return this._isVersion10;
   }

   public void setVersion10(boolean value) {
      this._isVersion10 = value;
   }
}
