package com.streamsets.pipeline.stage.processor.fieldhasher;

import com.streamsets.pipeline.lib.hashing.HashingUtil;

public enum HashType {
   MD5("MD5", com.streamsets.pipeline.lib.hashing.HashingUtil.HashType.MD5),
   SHA1("SHA-1", com.streamsets.pipeline.lib.hashing.HashingUtil.HashType.SHA1),
   SHA256("SHA-256", com.streamsets.pipeline.lib.hashing.HashingUtil.HashType.SHA256),
   SHA512("SHA-512", com.streamsets.pipeline.lib.hashing.HashingUtil.HashType.SHA512),
   MURMUR3_128("murmur3_128", com.streamsets.pipeline.lib.hashing.HashingUtil.HashType.MURMUR3_128);

   private String digest;
   private HashingUtil.HashType hashType;

   private HashType(String digest, HashingUtil.HashType hashType) {
      this.digest = digest;
      this.hashType = hashType;
   }

   public HashingUtil.HashType getHashType() {
      return this.hashType;
   }

   public String getDigest() {
      return this.digest;
   }

   // $FF: synthetic method
   private static HashType[] $values() {
      return new HashType[]{MD5, SHA1, SHA256, SHA512, MURMUR3_128};
   }
}
