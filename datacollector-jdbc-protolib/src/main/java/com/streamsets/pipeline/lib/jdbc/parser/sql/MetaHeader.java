package com.streamsets.pipeline.lib.jdbc.parser.sql;

import com.streamsets.pipeline.api.Record;
import java.util.EnumMap;
import java.util.Map;

public enum MetaHeader {
   LOB_COLUMN_HEADER,
   LOB_TYPE_HEADER,
   LOB_LENGTH_HEADER,
   LOB_OFFSET_HEADER;

   private static final String PREFIX = "internal.";
   private static final EnumMap stringValues = new EnumMap(MetaHeader.class);

   public String string() {
      return (String)stringValues.get(this);
   }

   public static void addToMap(Map map, String lobColumn, String lobType, String lobLength, String lobOffset) {
      map.put(LOB_COLUMN_HEADER.string(), lobColumn);
      map.put(LOB_TYPE_HEADER.string(), lobType);
      map.put(LOB_LENGTH_HEADER.string(), lobLength);
      map.put(LOB_OFFSET_HEADER.string(), lobOffset);
   }

   public static void removeFromMap(Map map) {
      MetaHeader[] var1 = values();
      int var2 = var1.length;

      for(int var3 = 0; var3 < var2; ++var3) {
         MetaHeader metaHeader = var1[var3];
         map.remove(metaHeader.string());
      }

   }

   public static void removeFromHeader(Record.Header header) {
      MetaHeader[] var1 = values();
      int var2 = var1.length;

      for(int var3 = 0; var3 < var2; ++var3) {
         MetaHeader metaHeader = var1[var3];
         header.deleteAttribute(metaHeader.string());
      }

   }

   // $FF: synthetic method
   private static MetaHeader[] $values() {
      return new MetaHeader[]{LOB_COLUMN_HEADER, LOB_TYPE_HEADER, LOB_LENGTH_HEADER, LOB_OFFSET_HEADER};
   }

   static {
      stringValues.put(LOB_COLUMN_HEADER, "internal.lobColumn");
      stringValues.put(LOB_TYPE_HEADER, "internal.lobType");
      stringValues.put(LOB_OFFSET_HEADER, "internal.lobOffset");
      stringValues.put(LOB_LENGTH_HEADER, "internal.lobLength");
   }
}
