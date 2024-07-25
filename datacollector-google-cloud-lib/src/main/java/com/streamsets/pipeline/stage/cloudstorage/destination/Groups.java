package com.streamsets.pipeline.stage.cloudstorage.destination;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   GCS("GCS"),
   DATA_FORMAT("Data Format"),
   CREDENTIALS("Credentials");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{GCS, DATA_FORMAT, CREDENTIALS};
   }
}
