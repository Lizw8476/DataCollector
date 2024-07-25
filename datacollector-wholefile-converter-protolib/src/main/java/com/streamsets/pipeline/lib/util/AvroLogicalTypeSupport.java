package com.streamsets.pipeline.lib.util;

import org.apache.avro.Schema;

public class AvroLogicalTypeSupport {
   private final boolean logicalTypeExists;

   private AvroLogicalTypeSupport(boolean logicalTypeExists) {
      this.logicalTypeExists = logicalTypeExists;
   }

   public boolean isLogicalTypeSupported() {
      return this.logicalTypeExists;
   }

   public static AvroLogicalTypeSupport getAvroLogicalTypeSupport() {
      Class schemaClass = Schema.class;

      AvroLogicalTypeSupport avroLogicalTypeSupport;
      try {
         schemaClass.getDeclaredMethod("getLogicalType", (Class[])null);
         avroLogicalTypeSupport = new AvroLogicalTypeSupport(true);
      } catch (NoSuchMethodException var3) {
         avroLogicalTypeSupport = new AvroLogicalTypeSupport(false);
      }

      return avroLogicalTypeSupport;
   }
}
