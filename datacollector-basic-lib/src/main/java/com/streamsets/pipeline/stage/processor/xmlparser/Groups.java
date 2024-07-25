package com.streamsets.pipeline.stage.processor.xmlparser;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   XML;

   public String getLabel() {
      return "Parse";
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{XML};
   }
}
