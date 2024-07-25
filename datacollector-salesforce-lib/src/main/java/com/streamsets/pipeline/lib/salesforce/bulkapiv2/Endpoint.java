package com.streamsets.pipeline.lib.salesforce.bulkapiv2;

import java.net.URI;

public enum Endpoint {
   JOBS_BASE("%s/services/data/v%.1f/jobs/"),
   JOBS(JOBS_BASE.asFormat() + "%s/"),
   JOB(JOBS.asFormat() + "%s"),
   QUERY_JOB(JOBS_BASE.asFormat() + JobSelector.QUERY.asString() + "/%s"),
   QUERY_JOB_RESULTS(JOBS_BASE.asFormat() + JobSelector.QUERY.asString() + "/%s/results"),
   INGEST_JOB(JOBS_BASE.asFormat() + JobSelector.INGEST.asString() + "/%s"),
   INGEST_JOB_BATCHES(JOBS_BASE.asFormat() + JobSelector.INGEST.asString() + "/%s/batches"),
   INGEST_JOB_FAILED_RESULTS(JOBS_BASE.asFormat() + JobSelector.INGEST.asString() + "/%s/failedResults");

   private final String format;

   private Endpoint(String value) {
      this.format = value;
   }

   public String asFormat() {
      return this.format;
   }

   public URI asURI(Object... args) {
      return URI.create(String.format(this.format, args));
   }

   // $FF: synthetic method
   private static Endpoint[] $values() {
      return new Endpoint[]{JOBS_BASE, JOBS, JOB, QUERY_JOB, QUERY_JOB_RESULTS, INGEST_JOB, INGEST_JOB_BATCHES, INGEST_JOB_FAILED_RESULTS};
   }
}
