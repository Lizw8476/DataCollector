package com.streamsets.datacollector.execution.metering;

import com.streamsets.datacollector.execution.MeteringParameters;

public class MeteringParametersImpl implements MeteringParameters {
   private String jobId;
   private String jobActiveId;
   private String user;
   private String runId;

   public MeteringParametersImpl() {
   }

   public MeteringParametersImpl(String jobId, String jobActiveId, String user, String runId) {
      this.jobId = jobId;
      this.jobActiveId = jobActiveId;
      this.user = user;
      this.runId = runId;
   }

   public String getJobId() {
      return this.jobId;
   }

   public MeteringParametersImpl setJobId(String jobId) {
      this.jobId = jobId;
      return this;
   }

   public String getJobActiveId() {
      return this.jobActiveId;
   }

   public MeteringParametersImpl setJobActiveId(String jobActiveId) {
      this.jobActiveId = jobActiveId;
      return this;
   }

   public String getUser() {
      return this.user;
   }

   public MeteringParametersImpl setUser(String user) {
      this.user = user;
      return this;
   }

   public String getRunId() {
      return this.runId;
   }

   public MeteringParametersImpl setRunId(String runId) {
      this.runId = runId;
      return this;
   }
}
