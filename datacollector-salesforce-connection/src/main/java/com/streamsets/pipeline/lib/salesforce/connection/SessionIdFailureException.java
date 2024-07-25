package com.streamsets.pipeline.lib.salesforce.connection;

public class SessionIdFailureException extends Exception {
   public SessionIdFailureException() {
      super("Failure to obtain Salesforce session ID.");
   }
}
