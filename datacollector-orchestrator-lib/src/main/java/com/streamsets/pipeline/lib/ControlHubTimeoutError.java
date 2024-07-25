package com.streamsets.pipeline.lib;

import javax.ws.rs.core.Response;

public class ControlHubTimeoutError extends Exception {
   private final Response.Status status;
   private final String message;

   public ControlHubTimeoutError(Response.Status status, String message) {
      this.status = status;
      this.message = message;
   }

   public Response.Status getStatus() {
      return this.status;
   }

   public String getMessage() {
      return this.message;
   }
}
