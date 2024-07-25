package com.streamsets.pipeline.stage.origin.couchbase;

import java.util.Map;

public class CouchbaseGauge {
   private static final String STATUS_GAUGE_LABEL = "Status";
   private static final String BUCKET_GAUGE_LABEL = "Bucket";
   private static final String COLLECTION_GAUGE_LABEL = "Collection";
   private static final String SCOPE_GAUGE_LABEL = "Scope";
   private static final String CURRENT_INTERVAL_GAUGE_LABEL = "Current Interval";

   private CouchbaseGauge() {
   }

   public static void init(Map gaugeMap) {
      gaugeMap.put("Status", CouchbaseGauge.Status.ON_HOLD);
      gaugeMap.put("Bucket", "");
      gaugeMap.put("Collection", "");
      gaugeMap.put("Scope", "");
      gaugeMap.put("Current Interval", "");
   }

   public static void updateLocationGauge(Map gaugeMap, CouchbaseLocationSelect location, long offset, long nextOffset) {
      gaugeMap.put("Bucket", location == null ? "" : location.getBucket());
      gaugeMap.put("Collection", location == null ? "" : location.getCollection());
      gaugeMap.put("Scope", location == null ? "" : location.getScope());
      gaugeMap.put("Current Interval", String.format("%s - %s", offset, nextOffset));
   }

   public static void updateStatusGauge(Map gaugeMap, Status status) {
      gaugeMap.put("Status", status.name());
   }

   public static enum Status {
      ON_HOLD,
      ERROR,
      EXECUTING_QUERY,
      PROCESSING,
      BATCH_GENERATED,
      REQUESTING_BATCH,
      WAITING_FOR_RATE_LIMIT_PERMIT,
      ACQUIRED_RATE_LIMIT_PERMIT;

      // $FF: synthetic method
      private static Status[] $values() {
         return new Status[]{ON_HOLD, ERROR, EXECUTING_QUERY, PROCESSING, BATCH_GENERATED, REQUESTING_BATCH, WAITING_FOR_RATE_LIMIT_PERMIT, ACQUIRED_RATE_LIMIT_PERMIT};
      }
   }
}
