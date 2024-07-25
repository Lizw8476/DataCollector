package com.streamsets.pipeline.lib.salesforce.bulkapiv2;

public enum LineEnding {
   CRLF,
   LF;

   // $FF: synthetic method
   private static LineEnding[] $values() {
      return new LineEnding[]{CRLF, LF};
   }
}
