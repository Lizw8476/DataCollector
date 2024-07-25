package com.streamsets.pipeline.lib.salesforce.bulkapiv2.companion;

import org.antlr.v4.runtime.TokenStream;
import soql.SOQLParser;

public class SOQLRewriterListenerForPartition extends SOQLRewriterListener {
   private final String initialOffset;
   private final String finalOffset;
   private final boolean ignoreInitialOffset;

   public SOQLRewriterListenerForPartition(TokenStream tokens, String column, String initialOffset, String finalOffset, boolean ignoreInitialOffset) {
      super(tokens, column);
      this.initialOffset = initialOffset;
      this.finalOffset = finalOffset;
      this.ignoreInitialOffset = ignoreInitialOffset;
   }

   public void enterFieldExpression(SOQLParser.FieldExpressionContext context) {
      if (!this.done) {
         if (context.fieldElement().getText().equalsIgnoreCase(this.column)) {
            String delimiter = this.getValueDelimiter(context);
            this.rewriter.replace(context.comparisonOperator().start, this.ignoreInitialOffset ? ">" : ">=");
            this.rewriter.replace(context.stop, String.join("", delimiter, this.initialOffset, delimiter));
            this.rewriter.insertAfter(context.stop, String.join(" ", "", "and", this.column, "<=", String.join("", delimiter, this.finalOffset, delimiter)));
         }

         this.done = true;
      }

   }
}
