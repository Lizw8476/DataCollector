package com.streamsets.pipeline.stage.connection.remote;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;
import org.apache.commons.vfs2.provider.ftps.FtpsMode;

@GenerateResourceBundle
public enum FTPSMode implements Label {
   EXPLICIT("Explicit", FtpsMode.EXPLICIT),
   IMPLICIT("Implicit", FtpsMode.IMPLICIT);

   private final String label;
   private final FtpsMode mode;

   private FTPSMode(String label, FtpsMode mode) {
      this.label = label;
      this.mode = mode;
   }

   public String getLabel() {
      return this.label;
   }

   public FtpsMode getMode() {
      return this.mode;
   }

   // $FF: synthetic method
   private static FTPSMode[] $values() {
      return new FTPSMode[]{EXPLICIT, IMPLICIT};
   }
}
