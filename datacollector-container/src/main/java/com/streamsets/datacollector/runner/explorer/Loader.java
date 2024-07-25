package com.streamsets.datacollector.runner.explorer;

import com.streamsets.datacollector.validation.Issues;
import java.util.function.Function;

public interface Loader {
   Response getCurrent();

   Response load(long var1);

   Response cancel();

   Object use(Function var1);

   void discard();

   public static class Response {
      private final Status status;
      private final Issues issues;

      public Response(Status status, Issues issues) {
         this.status = status;
         this.issues = issues;
      }

      public Status getStatus() {
         return this.status;
      }

      public Issues getIssues() {
         return this.issues;
      }

      public String toString() {
         return "Response{status=" + this.status + ", issues=" + this.issues + '}';
      }
   }

   public static enum Status {
      NOT_LOADED,
      PREPARE_LOAD,
      LOADING,
      LOAD_CANCELED,
      LOAD_ERROR,
      LOAD_TIMEOUT,
      LOADED;

      // $FF: synthetic method
      private static Status[] $values() {
         return new Status[]{NOT_LOADED, PREPARE_LOAD, LOADING, LOAD_CANCELED, LOAD_ERROR, LOAD_TIMEOUT, LOADED};
      }
   }
}
