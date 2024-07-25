package com.streamsets.pipeline.stage.processor.base64;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   BASE64;

   public String getLabel() {
      return "Base64";
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{BASE64};
   }
}
