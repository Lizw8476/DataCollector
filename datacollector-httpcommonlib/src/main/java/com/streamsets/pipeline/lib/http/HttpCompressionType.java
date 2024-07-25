package com.streamsets.pipeline.lib.http;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum HttpCompressionType implements Label {
   NONE("None", null),
   SNAPPY("Snappy", "snappy"),
   GZIP("GZip", "gzip");

   private final String label;
   private final String value;

   private HttpCompressionType(String label, String value) {
      this.label = label;
      this.value = value;
   }

   public String getLabel() {
      return this.label;
   }

   public String getValue() {
      return this.value;
   }

   // $FF: synthetic method
   private static HttpCompressionType[] $values() {
      return new HttpCompressionType[]{NONE, SNAPPY, GZIP};
   }
}
