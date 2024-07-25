package com.streamsets.pipeline.stage.origin.remote;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Groups implements Label {
   REMOTE("SFTP/FTP/FTPS"),
   CREDENTIALS("Credentials"),
   ERROR("Error Handling"),
   DATA_FORMAT("Data Format"),
   POST_PROCESSING("Post Processing");

   private final String label;

   private Groups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Groups[] $values() {
      return new Groups[]{REMOTE, CREDENTIALS, ERROR, DATA_FORMAT, POST_PROCESSING};
   }
}
