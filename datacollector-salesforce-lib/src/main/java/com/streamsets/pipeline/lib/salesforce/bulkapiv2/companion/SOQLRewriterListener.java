package com.streamsets.pipeline.lib.salesforce.bulkapiv2.companion;

import org.antlr.v4.runtime.TokenStream;
import org.antlr.v4.runtime.TokenStreamRewriter;
import soql.SOQLBaseListener;
import soql.SOQLParser;

public abstract class SOQLRewriterListener extends SOQLBaseListener {
   protected final String column;
   protected final TokenStreamRewriter rewriter;
   protected boolean done = false;

   public SOQLRewriterListener(TokenStream tokens, String column) {
      this.column = column;
      this.rewriter = new TokenStreamRewriter(tokens);
   }

   public String getValueDelimiter(SOQLParser.FieldExpressionContext context) {
      String value = context.value().getText();
      value = value == null ? value : value.trim();
      return value == null || value.length() < 2 || (!value.startsWith("'") || !value.endsWith("'")) && (!value.startsWith("\"") || !value.endsWith("\"")) ? "" : value.substring(0, 1);
   }

   public TokenStreamRewriter getRewriter() {
      return this.rewriter;
   }
}
