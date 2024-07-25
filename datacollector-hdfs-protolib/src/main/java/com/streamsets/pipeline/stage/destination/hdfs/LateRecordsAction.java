package com.streamsets.pipeline.stage.destination.hdfs;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum LateRecordsAction implements Label {
   SEND_TO_ERROR("Send to error"),
   SEND_TO_LATE_RECORDS_FILE("Send to late records file");

   private final String label;

   private LateRecordsAction(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static LateRecordsAction[] $values() {
      return new LateRecordsAction[]{SEND_TO_ERROR, SEND_TO_LATE_RECORDS_FILE};
   }
}
