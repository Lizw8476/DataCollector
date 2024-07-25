package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector;

public enum MeinongClass {
   MISSING("missing"),
   VOID("void"),
   EMPTY("empty"),
   PRESENT("present");

   public final String caption;

   private MeinongClass(String caption) {
      this.caption = caption;
   }

   // $FF: synthetic method
   private static MeinongClass[] $values() {
      return new MeinongClass[]{MISSING, VOID, EMPTY, PRESENT};
   }
}
