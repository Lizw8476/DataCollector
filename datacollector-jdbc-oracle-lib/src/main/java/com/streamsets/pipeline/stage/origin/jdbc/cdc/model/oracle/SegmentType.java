package com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle;

public enum SegmentType {
   UNKNOWN("UNKNOWN", (short)0),
   INDEX("INDEX", (short)1),
   TABLE("TABLE", (short)2),
   TABLE_PARTITION("TABLE PARTITION", (short)19),
   INDEX_PARTITION("INDEX PARTITION", (short)20),
   TABLE_SUBPARTITION("TABLE SUBPARTITION", (short)34),
   UNSUPPORTED("UNSUPPORTED", (short)-1);

   public final String name;
   public final short code;

   private SegmentType(String name, short code) {
      this.name = name;
      this.code = code;
   }

   public String getName() {
      return this.name;
   }

   public short getCode() {
      return this.code;
   }

   // $FF: synthetic method
   private static SegmentType[] $values() {
      return new SegmentType[]{UNKNOWN, INDEX, TABLE, TABLE_PARTITION, INDEX_PARTITION, TABLE_SUBPARTITION, UNSUPPORTED};
   }
}
