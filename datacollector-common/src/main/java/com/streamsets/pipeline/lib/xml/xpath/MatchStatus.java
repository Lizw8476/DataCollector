package com.streamsets.pipeline.lib.xml.xpath;

public enum MatchStatus {
   ELEMENT_MATCH,
   ELEMENT_NOT_MATCH,
   UNDETERMINED;

   // $FF: synthetic method
   private static MatchStatus[] $values() {
      return new MatchStatus[]{ELEMENT_MATCH, ELEMENT_NOT_MATCH, UNDETERMINED};
   }
}
