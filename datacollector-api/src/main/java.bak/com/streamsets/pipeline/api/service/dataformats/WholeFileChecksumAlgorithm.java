package com.streamsets.pipeline.api.service.dataformats;

import com.streamsets.pipeline.api.Label;

public enum WholeFileChecksumAlgorithm implements Label {
   MD5("MD5"),
   SHA1("SHA1"),
   SHA256("SHA256"),
   SHA512("SHA512"),
   MURMUR3_32("MURMUR3_32"),
   MURMUR3_128("MURMUR3_128");

   private final String label;

   private WholeFileChecksumAlgorithm(String label) {
      this.label = label;
   }

   public String getLabel() {
      return this.label;
   }

   // $FF: synthetic method
   private static WholeFileChecksumAlgorithm[] $values() {
      return new WholeFileChecksumAlgorithm[]{MD5, SHA1, SHA256, SHA512, MURMUR3_32, MURMUR3_128};
   }
}
