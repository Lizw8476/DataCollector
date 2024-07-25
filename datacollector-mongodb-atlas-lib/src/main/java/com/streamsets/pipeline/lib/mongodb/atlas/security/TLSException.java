package com.streamsets.pipeline.lib.mongodb.atlas.security;

public class TLSException extends RuntimeException {
   public TLSException(Throwable cause) {
      super(cause);
   }

   public TLSException(String message) {
      super(message);
   }

   public TLSException(String message, Throwable cause) {
      super(message, cause);
   }
}
