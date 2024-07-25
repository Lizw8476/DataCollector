package com.streamsets.pipeline.lib.crypto;

import com.streamsets.pipeline.api.ErrorCode;

public enum CryptoErrors implements ErrorCode {
   CRYPTO_01("Unable to get credentials provider for AWS: '{}'"),
   CRYPTO_02("Expected decryption input to be a BYTE_ARRAY but found '{}'"),
   CRYPTO_03("Received a '{}' but complex field types are not supported"),
   CRYPTO_04("The value '{}' is not a valid integer"),
   CRYPTO_05("The value '{}' must be in the range {} and {}"),
   CRYPTO_06("Data key caching is not supported without a key derivation function (KDF).\nPlease choose a compatible cipher or disable data key caching."),
   CRYPTO_07("Error while encrypting/decrypting data: {}");

   private final String message;

   private CryptoErrors(String message) {
      this.message = message;
   }

   public String getCode() {
      return this.name();
   }

   public String getMessage() {
      return this.message;
   }

   // $FF: synthetic method
   private static CryptoErrors[] $values() {
      return new CryptoErrors[]{CRYPTO_01, CRYPTO_02, CRYPTO_03, CRYPTO_04, CRYPTO_05, CRYPTO_06, CRYPTO_07};
   }
}
