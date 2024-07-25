package com.streamsets.datacollector.vault;

public class VaultRuntimeException extends RuntimeException {
   public VaultRuntimeException(String message) {
      super(message);
   }

   public VaultRuntimeException(String message, Throwable cause) {
      super(message, cause);
   }

   public VaultRuntimeException(Exception e) {
      super(e);
   }
}
