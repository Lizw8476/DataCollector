package com.streamsets.pipeline.stage.connection.remote;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;
import org.apache.commons.vfs2.provider.ftps.FtpsDataChannelProtectionLevel;

@GenerateResourceBundle
public enum FTPSDataChannelProtectionLevel implements Label {
   CLEAR("Clear", FtpsDataChannelProtectionLevel.C),
   PRIVATE("Private", FtpsDataChannelProtectionLevel.P);

   private final String label;
   private final FtpsDataChannelProtectionLevel level;

   private FTPSDataChannelProtectionLevel(String label, FtpsDataChannelProtectionLevel level) {
      this.label = label;
      this.level = level;
   }

   public String getLabel() {
      return this.label;
   }

   public FtpsDataChannelProtectionLevel getLevel() {
      return this.level;
   }

   // $FF: synthetic method
   private static FTPSDataChannelProtectionLevel[] $values() {
      return new FTPSDataChannelProtectionLevel[]{CLEAR, PRIVATE};
   }
}
