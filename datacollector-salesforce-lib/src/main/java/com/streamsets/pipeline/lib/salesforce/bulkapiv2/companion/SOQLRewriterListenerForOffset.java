package com.streamsets.pipeline.lib.salesforce.bulkapiv2.companion;

import org.antlr.v4.runtime.TokenStream;
import soql.SOQLParser;

public class SOQLRewriterListenerForOffset extends SOQLRewriterListener {
   private final String offset;

   public SOQLRewriterListenerForOffset(TokenStream tokens, String column, String offset) {
      super(tokens, column);
      this.offset = offset;
   }

   public void enterFieldExpression(SOQLParser.FieldExpressionContext context) {
      if (!this.done) {
         if (context.fieldElement().getText().equalsIgnoreCase(this.column)) {
            String delimiter = this.getValueDelimiter(context);
            this.rewriter.replace(context.comparisonOperator().start, ">");
            this.rewriter.replace(context.stop, String.join("", delimiter, this.offset, delimiter));
         }

         this.done = true;
      }

   }

   public void enterFieldList(SOQLParser.FieldListContext context) {
      this.rewriter.replace(context.start, context.stop, this.column);
   }
}
