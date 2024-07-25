package com.streamsets.pipeline.lib.parser.net.syslog;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum SyslogFramingMode implements Label {
   OCTET_COUNTING("Octet Counting"),
   NON_TRANSPARENT_FRAMING("Non-transparent-framing");

   private final String label;

   private SyslogFramingMode(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static SyslogFramingMode[] $values() {
      return new SyslogFramingMode[]{OCTET_COUNTING, NON_TRANSPARENT_FRAMING};
   }
}
