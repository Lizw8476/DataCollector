package com.streamsets.pipeline.stage.connection.remote;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum Protocol implements Label {
   SFTP("SFTP"),
   FTP("FTP"),
   FTPS("FTPS");

   private final String label;

   private Protocol(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static Protocol[] $values() {
      return new Protocol[]{SFTP, FTP, FTPS};
   }
}
