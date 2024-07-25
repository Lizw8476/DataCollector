package com.streamsets.pipeline.lib.http;

import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Label;

@GenerateResourceBundle
public enum HttpErrorLabels implements Label {
   TIMEOUT("Timeout", "Retries for timeout"),
   STATUS("Http status", "Retries for status"),
   TOKEN("Security token expired", "Retries for token expiretion"),
   UNSPECIFIC("Unspecific error", "Retries for unspecified error");

   private final String label;
   private final String retriesLabel;

   private HttpErrorLabels(String label, String retriesLabel) {
      this.label = label;
      this.retriesLabel = retriesLabel;
   }

   public String getLabel() {
      return this.label;
   }

   public String getRetriesLabel() {
      return this.retriesLabel;
   }

   // $FF: synthetic method
   private static HttpErrorLabels[] $values() {
      return new HttpErrorLabels[]{TIMEOUT, STATUS, TOKEN, UNSPECIFIC};
   }
}
