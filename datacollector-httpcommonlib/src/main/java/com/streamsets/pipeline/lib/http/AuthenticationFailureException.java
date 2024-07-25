package com.streamsets.pipeline.lib.http;

public class AuthenticationFailureException extends Exception {
   public AuthenticationFailureException() {
   }

   public AuthenticationFailureException(String msg) {
      super(msg);
   }

   public AuthenticationFailureException(Throwable cause) {
      super(cause);
   }
}
