package com.streamsets.pipeline.stage.processor.expression;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   EXPRESSIONS;

   public String getLabel() {
      return "Expressions";
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{EXPRESSIONS};
   }
}
