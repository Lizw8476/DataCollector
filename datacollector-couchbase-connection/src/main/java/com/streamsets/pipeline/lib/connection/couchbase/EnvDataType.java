package com.streamsets.pipeline.lib.connection.couchbase;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum EnvDataType implements Label {
   STRING("String", String.class),
   INT("int", Integer.TYPE),
   LONG("long", Long.TYPE),
   DOUBLE("double", Double.TYPE),
   BOOLEAN("boolean", Boolean.TYPE);

   private final String label;
   private final Class className;

   private EnvDataType(String label, Class className) {
      this.label = label;
      this.className = className;
   }

   public String getLabel() {
      return this.label;
   }

   public Class getClassName() {
      return this.className;
   }

   // $FF: synthetic method
   private static EnvDataType[] $values() {
      return new EnvDataType[]{STRING, INT, LONG, DOUBLE, BOOLEAN};
   }
}
