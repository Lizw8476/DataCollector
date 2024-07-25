package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum OnStagePreConditionFailure implements Label {
   CONTINUE("Include without Processing"),
   TO_ERROR("Send to Error");

   private final String label;

   private OnStagePreConditionFailure(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static OnStagePreConditionFailure[] $values() {
      return new OnStagePreConditionFailure[]{CONTINUE, TO_ERROR};
   }
}
