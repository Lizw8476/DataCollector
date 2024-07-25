package com.streamsets.pipeline.stage.processor.mapper;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   MAPPER;

   public String getLabel() {
      return "Mapper";
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{MAPPER};
   }
}
