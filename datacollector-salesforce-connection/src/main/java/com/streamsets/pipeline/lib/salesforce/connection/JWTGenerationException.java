package com.streamsets.pipeline.lib.salesforce.connection;

public class JWTGenerationException extends Exception {
   public JWTGenerationException() {
      super("Problem generating JWT for Salesforce.");
   }
}
