package com.streamsets.datacollector.execution;

public interface MeteringParameters {
   MeteringParameters EMPTY = new MeteringParameters() {
      public String getJobId() {
         return "";
      }

      public String getJobActiveId() {
         return "";
      }

      public String getUser() {
         return "";
      }

      public String getRunId() {
         return "";
      }
   };

   String getJobId();

   String getJobActiveId();

   String getUser();

   String getRunId();
}
