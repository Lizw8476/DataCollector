package com.streamsets.pipeline.stage.destination.remote;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   REMOTE("SFTP/FTP/FTPS"),
   CREDENTIALS("Credentials"),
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
      return new Groups[]{REMOTE, CREDENTIALS, DATA_FORMAT};
   }
}
