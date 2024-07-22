package com.streamsets.pipeline.api;

@GenerateResourceBundle
public enum OnRecordError implements Label {
   DISCARD("Discard"),
   TO_ERROR("Send to Error"),
   STOP_PIPELINE("Stop Pipeline");

   private final String label;

   private OnRecordError(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static OnRecordError[] $values() {
      return new OnRecordError[]{DISCARD, TO_ERROR, STOP_PIPELINE};
   }
}
