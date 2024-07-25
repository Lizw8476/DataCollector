package com.streamsets.pipeline.stage.util.http;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum HttpMetricsLabels implements Label {
   RECORD_TIMER("record.timer", "Record Processing"),
   REQUEST_TIMER("request.timer", "Request"),
   SUCCESSFUL_REQUEST_TIMER("successfulRequest.timer", "Successful Request"),
   INITIAL_PAGE_RESOLUTION("initialPageResolution.timer", "Initial Page Resolution"),
   SUBSEQUENT_PAGE_RESOLUTION("subsequentPagesResolution.timer", "Subsequent Pages Resolution"),
   STATUS_COUNTER("Status", "Http Status"),
   ERROR_COUNTER("Errors", "Communication Errors"),
   RETRIES_COUNTER("Retries", "Retries");

   private final String label;
   private final String name;

   private HttpMetricsLabels(String label, String name) {
      this.label = label;
      this.name = name;
   }

   public String getLabel() {
      return this.label;
   }

   public String getName() {
      return this.name;
   }

   // $FF: synthetic method
   private static HttpMetricsLabels[] $values() {
      return new HttpMetricsLabels[]{RECORD_TIMER, REQUEST_TIMER, SUCCESSFUL_REQUEST_TIMER, INITIAL_PAGE_RESOLUTION, SUBSEQUENT_PAGE_RESOLUTION, STATUS_COUNTER, ERROR_COUNTER, RETRIES_COUNTER};
   }
}
