package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum TextFieldMissingAction implements Label {
   IGNORE("Ignore the error"),
   ERROR("Report error");

   private String label;

   private TextFieldMissingAction(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static TextFieldMissingAction[] $values() {
      return new TextFieldMissingAction[]{IGNORE, ERROR};
   }
}
