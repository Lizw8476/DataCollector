package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.Label;

public enum OnParseError implements Label {
   ERROR("ERROR"),
   IGNORE("IGNORE"),
   INCLUDE_AS_STACK_TRACE("INCLUDE AS STACK TRACE");

   private final String label;

   private OnParseError(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static OnParseError[] $values() {
      return new OnParseError[]{ERROR, IGNORE, INCLUDE_AS_STACK_TRACE};
   }
}
