package com.streamsets.pipeline.lib;

import javax.ws.rs.core.Response;

public class ControlHubApiError extends Exception {
   private final Response.Status status;
   private final String message;

   public ControlHubApiError(Response.Status status, String message) {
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
