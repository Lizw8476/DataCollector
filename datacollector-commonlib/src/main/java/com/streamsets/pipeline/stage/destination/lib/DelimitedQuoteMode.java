package com.streamsets.pipeline.stage.destination.lib;

import com.streamsets.pipeline.api.Label;
import org.apache.commons.csv.QuoteMode;

public enum DelimitedQuoteMode implements Label {
   ALL("Quote all fields", QuoteMode.ALL),
   MINIMAL("Quote only fields that contain special characters", QuoteMode.MINIMAL),
   NONE("Never quote", QuoteMode.NONE);

   private String label;
   private QuoteMode quoteMode;

   private DelimitedQuoteMode(String label, QuoteMode quoteMode) {
      this.label = label;
      this.quoteMode = quoteMode;
   }

   public String getLabel() {
      return this.label;
   }

   public QuoteMode getQuoteMode() {
      return this.quoteMode;
   }

   // $FF: synthetic method
   private static DelimitedQuoteMode[] $values() {
      return new DelimitedQuoteMode[]{ALL, MINIMAL, NONE};
   }
}
