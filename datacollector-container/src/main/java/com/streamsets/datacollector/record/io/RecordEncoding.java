package com.streamsets.datacollector.record.io;

import com.streamsets.pipeline.api.impl.Utils;
import java.io.IOException;

public enum RecordEncoding {
   JSON1((byte)-95),
   KRYO1((byte)-94);

   public static final RecordEncoding DEFAULT = JSON1;
   private final byte magicNumber;

   private RecordEncoding(byte magicNumber) {
      this.magicNumber = magicNumber;
   }

   public byte getMagicNumber() {
      return this.magicNumber;
   }

   public static RecordEncoding getEncoding(String name) throws IOException {
      RecordEncoding encoding = DEFAULT;
      if (name != null) {
         try {
            encoding = valueOf(name);
         } catch (IllegalArgumentException var3) {
            throw new IOException(Utils.format("Unsupported encoding '{}'", new Object[]{encoding}));
         }
      }

      return encoding;
   }

   public static RecordEncoding getEncoding(byte magicNumber) throws IOException {
      RecordEncoding[] var1 = values();
      int var2 = var1.length;

      for(int var3 = 0; var3 < var2; ++var3) {
         RecordEncoding encoding = var1[var3];
         if (encoding.getMagicNumber() == magicNumber) {
            return encoding;
         }
      }

      throw new IOException(String.format("Unsupported magic number '0x%X'", magicNumber));
   }

   // $FF: synthetic method
   private static RecordEncoding[] $values() {
      return new RecordEncoding[]{JSON1, KRYO1};
   }
}
