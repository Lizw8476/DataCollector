package com.streamsets.pipeline.config;

import com.streamsets.pipeline.api.Label;
import com.streamsets.pipeline.api.service.dataformats.WholeFileChecksumAlgorithm;
import com.streamsets.pipeline.lib.hashing.HashingUtil;

public enum ChecksumAlgorithm implements Label {
   MD5(HashingUtil.HashType.MD5, WholeFileChecksumAlgorithm.MD5),
   SHA1(HashingUtil.HashType.SHA1, WholeFileChecksumAlgorithm.SHA1),
   SHA256(HashingUtil.HashType.SHA256, WholeFileChecksumAlgorithm.SHA256),
   SHA512(HashingUtil.HashType.SHA512, WholeFileChecksumAlgorithm.SHA512),
   MURMUR3_32(HashingUtil.HashType.MURMUR3_32, WholeFileChecksumAlgorithm.MURMUR3_32),
   MURMUR3_128(HashingUtil.HashType.MURMUR3_128, WholeFileChecksumAlgorithm.MURMUR3_128);

   HashingUtil.HashType hashType;
   WholeFileChecksumAlgorithm api;

   private ChecksumAlgorithm(HashingUtil.HashType hashType, WholeFileChecksumAlgorithm api) {
      this.hashType = hashType;
      this.api = api;
   }

   public String getLabel() {
      return this.hashType.name();
   }

   public HashingUtil.HashType getHashType() {
      return this.hashType;
   }

   public WholeFileChecksumAlgorithm toApi() {
      return this.api;
   }

   public static ChecksumAlgorithm forApi(WholeFileChecksumAlgorithm other) {
      if (other == null) {
         return null;
      } else {
         switch (other) {
            case MD5:
               return MD5;
            case SHA1:
               return SHA1;
            case SHA256:
               return SHA256;
            case SHA512:
               return SHA512;
            case MURMUR3_32:
               return MURMUR3_32;
            case MURMUR3_128:
               return MURMUR3_128;
            default:
               throw new IllegalArgumentException("Unknown algorithm: " + other.name());
         }
      }
   }

   // $FF: synthetic method
   private static ChecksumAlgorithm[] $values() {
      return new ChecksumAlgorithm[]{MD5, SHA1, SHA256, SHA512, MURMUR3_32, MURMUR3_128};
   }
}
