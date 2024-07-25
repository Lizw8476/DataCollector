package com.streamsets.pipeline.stage.connection.remote;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum RemoteConnectionGroups implements Label {
   SFTP_FTP_FTPS("SFTP/FTP/FTPS"),
   CREDENTIALS("Credentials");

   private final String label;

   private RemoteConnectionGroups(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static RemoteConnectionGroups[] $values() {
      return new RemoteConnectionGroups[]{SFTP_FTP_FTPS, CREDENTIALS};
   }
}
