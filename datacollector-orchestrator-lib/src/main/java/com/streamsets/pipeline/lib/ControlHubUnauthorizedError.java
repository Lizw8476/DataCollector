package com.streamsets.pipeline.lib;

import javax.ws.rs.core.Response;

public class ControlHubUnauthorizedError extends Exception {
   private final Response.Status status;
   private final String message;

   public ControlHubUnauthorizedError(Response.Status status, String message) {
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
