package com.streamsets.pipeline.lib.generator.avro;

import com.streamsets.pipeline.api.Label;
import org.apache.avro.Schema;
import org.apache.avro.Schema.Type;

public enum AvroType implements Label {
   BOOLEAN("BOOLEAN", Type.BOOLEAN),
   INTEGER("INTEGER", Type.INT),
   LONG("LONG", Type.LONG),
   FLOAT("FLOAT", Type.FLOAT),
   DOUBLE("DOUBLE", Type.DOUBLE),
   STRING("STRING", Type.STRING);

   private final String label;
   private final Schema.Type type;

   private AvroType(String label, Schema.Type type) {
      this.label = label;
      this.type = type;
   }

   public String getLabel() {
      return this.label;
   }

   public Schema.Type getType() {
      return this.type;
   }

   // $FF: synthetic method
   private static AvroType[] $values() {
      return new AvroType[]{BOOLEAN, INTEGER, LONG, FLOAT, DOUBLE, STRING};
   }
}
