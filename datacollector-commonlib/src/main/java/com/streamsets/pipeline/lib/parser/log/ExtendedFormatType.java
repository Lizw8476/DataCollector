package com.streamsets.pipeline.lib.parser.log;

enum ExtendedFormatType {
   LEEF("leef"),
   CEF("cef");

   String label;

   private ExtendedFormatType(String label) {
      this.label = label;
   }

   // $FF: synthetic method
   private static ExtendedFormatType[] $values() {
      return new ExtendedFormatType[]{LEEF, CEF};
   }
}
