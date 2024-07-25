package com.streamsets.pipeline.stage.destination.couchbase;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   COUCHBASE("Couchbase"),
   CREDENTIALS("Credentials"),
   DOCUMENT("Document Handling"),
   DATA_FORMAT("Data Format");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{COUCHBASE, CREDENTIALS, DOCUMENT, DATA_FORMAT};
   }
}
