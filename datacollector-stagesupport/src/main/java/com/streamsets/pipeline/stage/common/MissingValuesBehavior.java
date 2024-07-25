package com.streamsets.pipeline.stage.common;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum MissingValuesBehavior implements Label {
   SEND_TO_ERROR("Send to error"),
   PASS_RECORD_ON("Pass the record along the pipeline unchanged");

   public static final MissingValuesBehavior DEFAULT = PASS_RECORD_ON;
   private final String label;

   private MissingValuesBehavior(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static MissingValuesBehavior[] $values() {
      return new MissingValuesBehavior[]{SEND_TO_ERROR, PASS_RECORD_ON};
   }
}
